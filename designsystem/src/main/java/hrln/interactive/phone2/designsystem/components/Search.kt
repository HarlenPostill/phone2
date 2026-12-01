package hrln.interactive.phone2.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateContentSize
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing

/** Auto reads the query and picks an app, a link, a web search or the assistant; Web and Ask always do that one. */
enum class SearchMode(val label: String) { Auto("Auto"), Web("Web"), Ask("Ask") }

/**
 * Search island (Components › Search island): 34-radius glass with the query, the Auto / Web / Ask
 * switch and, under it, [topHit].
 */
@Composable
fun SearchIsland(
    query: String,
    onQueryChange: (String) -> Unit,
    mode: SearchMode,
    onModeChange: (SearchMode) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    placeholders: List<String> = listOf("Search"),
    autoPick: ImageVector? = null,
    topHit: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val motion = Phone2.motion
    val type = Phone2.type.vita
    val shape = RoundedCornerShape(Size.islandRadius)
    Column(
        modifier
            .fillMaxWidth()
            .glass(shape, vita.pillOn.brush, vita, dropY = Spacing.s14, dropBlur = Spacing.s32, rim = vita.rim)
            .animateContentSize(motion.spring.firm.spec())
            .padding(Spacing.s6),
        verticalArrangement = Arrangement.spacedBy(Spacing.s6),
    ) {
        Row(
            Modifier.fillMaxWidth().height(Size.sphereLarge - Spacing.s4).padding(start = Spacing.s14, end = Spacing.s4),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) RollingPlaceholder(placeholders, type.query.copy(color = vita.mute))
                // A query kept from last time comes back with the cursor at its end
                var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
                if (field.text != query) field = TextFieldValue(query, TextRange(query.length))
                BasicTextField(
                    value = field,
                    onValueChange = { field = it; if (it.text != query) onQueryChange(it.text) },
                    singleLine = true,
                    textStyle = type.query.copy(color = vita.ink),
                    cursorBrush = SolidColor(vita.accent),
                    keyboardOptions = KeyboardOptions(imeAction = if (mode == SearchMode.Web) ImeAction.Search else ImeAction.Go),
                    keyboardActions = KeyboardActions(onAny = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
            ModeSwitch(mode, onModeChange, autoPick = autoPick)
        }
        topHit?.invoke(this)
    }
}

/** Hints that roll up one after another while the query is empty (every ambient / 8). */
@Composable
private fun RollingPlaceholder(hints: List<String>, style: androidx.compose.ui.text.TextStyle) {
    val motion = Phone2.motion
    var i by remember { mutableIntStateOf(0) }
    LaunchedEffect(hints) {
        while (hints.size > 1) { delay(motion.duration.ambient / 8L); i = (i + 1) % hints.size }
    }
    AnimatedContent(
        targetState = hints.getOrElse(i) { "" },
        transitionSpec = {
            (slideInVertically(motion.spring.firm.spec()) { it } + fadeIn(motion.tween(motion.duration.medium)))
                .togetherWith(slideOutVertically(motion.tween(motion.duration.medium)) { -it } + fadeOut(motion.tween(motion.duration.short)))
        },
        label = "placeholder",
    ) { BasicText(it, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/**
 * Auto / Web / Ask (Components › App switch): a [Segmented] whose Auto option also shows what
 * Auto picked.
 */
@Composable
fun ModeSwitch(mode: SearchMode, onChange: (SearchMode) -> Unit, modifier: Modifier = Modifier, autoPick: ImageVector? = null) {
    val type = Phone2.type.vita
    val motion = Phone2.motion
    Segmented(SearchMode.entries, mode, onChange, modifier) { m, text ->
        BasicText(m.label, style = type.body.copy(color = text, fontWeight = type.label.fontWeight))
        // Auto shows what it picked; the thumb's width follows on the firm spring
        if (m == SearchMode.Auto) {
            AnimatedContent(
                targetState = autoPick,
                transitionSpec = {
                    (scaleIn(motion.spring.bouncy.spec()) + fadeIn(motion.tween(motion.duration.short)))
                        .togetherWith(scaleOut(motion.tween(motion.duration.short)) + fadeOut(motion.tween(motion.duration.short)))
                        .using(SizeTransform(clip = false))
                },
                label = "auto pick",
            ) { icon -> if (icon != null) Glyph(icon, text, Size.iconSmall - Spacing.s4) }
        }
    }
}

/** The "↵" that marks what Enter will do; pops in on the bouncy spring. */
@Composable
private fun EnterMark(visible: Boolean, text: String, color: androidx.compose.ui.graphics.Color) {
    val motion = Phone2.motion
    AnimatedVisibility(
        visible,
        enter = scaleIn(motion.spring.bouncy.spec()) + fadeIn(motion.tween(motion.duration.short)),
        exit = scaleOut(motion.tween(motion.duration.short)) + fadeOut(motion.tween(motion.duration.short)),
    ) { BasicText(text, style = Phone2.type.vita.caption.copy(color = color)) }
}

/**
 * The top hit inside the island: `vita/topHit` card with a sphere, the name with the typed part
 * in green, "↵ OPENS", and up to three action chips.
 */
@Composable
fun TopHit(
    face: SphereFace,
    name: String,
    matched: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    enterHint: String? = "↵ OPENS",
) {
    val type = Phone2.type.vita
    val motion = Phone2.motion
    val shape = RoundedCornerShape(Size.topHitRadius)
    // Presses like a pill (no grey press rectangle)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) motion.pressedScale.pill else 1f, motion.spring.bouncy.spec(), label = "top hit press")
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .glass(shape, vita.topHit.brush, vita, dropY = Dp0, dropBlur = Dp0, rim = vita.topHit.start)
            .clickable(interaction, null, role = Role.Button, onClick = onOpen)
            .padding(Spacing.s10),
        verticalArrangement = Arrangement.spacedBy(Spacing.s10),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s10), verticalAlignment = Alignment.CenterVertically) {
            Sphere(face, Size.sphere - Spacing.s2)
            BasicText(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = vita.topHitText, fontWeight = type.badge.fontWeight)) { append(name.take(matched)) }
                    append(name.drop(matched))
                },
                style = type.hit.copy(color = vita.ink),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            EnterMark(enterHint != null, enterHint ?: "↵ OPENS", vita.topHitText)
        }
        if (actions.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                actions.take(3).forEach { (label, run) ->
                    val chip = remember { MutableInteractionSource() }
                    val chipPressed by chip.collectIsPressedAsState()
                    val chipScale by animateFloatAsState(if (chipPressed) motion.pressedScale.pill else 1f, motion.spring.bouncy.spec(), label = "action press")
                    Box(
                        Modifier
                            .weight(1f, fill = false)
                            .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                            .glass(CircleShape, vita.pillOn.brush, vita, dropY = Spacing.s2, dropBlur = Spacing.s6)
                            .clickable(chip, null, role = Role.Button, onClick = run)
                            .padding(horizontal = Spacing.s10 + Size.rimThin, vertical = Spacing.s6 + Size.rimThin),
                    ) { BasicText(label, style = type.body.copy(color = vita.topHitAction, fontWeight = type.label.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/** The ASK / WEB section captions (Geist Mono 10.5, `vita/mute`). */
@Composable
fun SectionCaption(text: String, modifier: Modifier = Modifier) {
    BasicText(text.uppercase(), style = Phone2.type.vita.caption.copy(color = vita.mute), modifier = modifier)
}

/** Ask card: `vita/ask` glass, the orb, the prompt and where it goes. */
@Composable
fun AskCard(prompt: String, detail: String, onClick: () -> Unit, modifier: Modifier = Modifier, enter: Boolean = false) {
    val type = Phone2.type.vita
    val shape = RoundedCornerShape(Size.cardRadius)
    PressRow(onClick, modifier
        .fillMaxWidth()
        .height(Size.notificationRow)
        .glass(shape, vita.ask.brush, vita, dropY = Spacing.s8, dropBlur = Spacing.s20)
        .padding(start = Spacing.s10, end = Spacing.s14)) {
        Orb(Size.sphere)
        Column(Modifier.weight(1f)) {
            BasicText(prompt, style = type.item.copy(color = vita.askText, fontWeight = type.query.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(detail, style = type.body.copy(color = vita.askMute), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        EnterMark(enter, "↵", vita.askMute)
        Glyph(Mdi.chevronRight, vita.askMute, Size.icon + Spacing.s4)
    }
}

/** A web row: glass "G", the suggestion, and the fill-in arrow. */
@Composable
fun WebRow(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = Mdi.google, enter: Boolean = false) {
    val wash by animateFloatAsState(if (enter) 1f else 0f, Phone2.motion.spring.firm.spec(), label = "web wash")
    val washColor = vita.rim.copy(alpha = 0.55f)
    PressRow(onClick, modifier
        .fillMaxWidth()
        .drawBehind { if (wash > 0f) drawRoundRect(washColor.copy(alpha = washColor.alpha * wash), cornerRadius = CornerRadius(size.height / 2)) }
        .padding(horizontal = Spacing.s8, vertical = Spacing.s6 + Size.rimThin)) {
        GlassIcon(icon)
        BasicText(text, style = Phone2.type.vita.item.copy(color = vita.ink), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        EnterMark(enter, "↵", vita.mute)
        Glyph(Mdi.arrowTopLeft, vita.mute, Size.icon)
    }
}

@Composable
private fun PressRow(onClick: () -> Unit, modifier: Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val motion = Phone2.motion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) motion.pressedScale.pill else 1f, motion.spring.bouncy.spec(), label = "row press")
    Row(
        Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.then(modifier).clickable(interaction, null, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

private val Dp0 = androidx.compose.ui.unit.Dp.Hairline
