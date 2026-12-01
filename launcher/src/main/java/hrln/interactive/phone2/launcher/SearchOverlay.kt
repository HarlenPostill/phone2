package hrln.interactive.phone2.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.CompositingStrategy
import kotlinx.coroutines.delay
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.lerp
import hrln.interactive.phone2.designsystem.Haptic
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.rememberHaptics
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.AskCard
import hrln.interactive.phone2.designsystem.components.GlassPill
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.SearchIsland
import hrln.interactive.phone2.designsystem.components.SearchMode
import hrln.interactive.phone2.designsystem.components.SectionCaption
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace
import hrln.interactive.phone2.designsystem.components.TopHit
import hrln.interactive.phone2.designsystem.components.WebRow

/**
 * What search keeps between openings (home.md › Pull down to search): close it by accident and
 * the query and mode are still there if you reopen it within [KEEP_MS]. Running a search, opening
 * a link or an app clears them.
 */
class SearchMemory {
    var query by mutableStateOf("")
    var mode by mutableStateOf<SearchMode?>(null)
    var closedAt = 0L

    fun clear() { query = ""; mode = null }

    companion object {
        const val KEEP_MS = 60_000L
    }
}

/**
 * Search (home.md › Pull down to search): the island comes down over a `vita/veil` as you pull
 * ([progress] follows the finger, then springs to 1 when [open]). Auto picks an app, a link, a web
 * search or the assistant from the query ([route]); Web always searches the web, Ask always asks the
 * default assistant. A "↵" marks what Enter will do.
 */
@Composable
fun SearchOverlay(
    memory: SearchMemory,
    startMode: SearchMode,
    open: Boolean,
    progress: () -> Float,
    apps: List<LaunchableApp>,
    repo: AppRepository,
    onClose: () -> Unit,
    onLaunch: (LaunchableApp) -> Unit,
) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    if (!open && progress() <= 0f) return

    val query = memory.query
    val mode = memory.mode ?: startMode
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(open) {
        if (open) {
            // Back within a minute of closing: carry on where you were
            if (System.currentTimeMillis() - memory.closedAt > SearchMemory.KEEP_MS) memory.clear()
            runCatching { focus.requestFocus() }
            keyboard?.show()
        } else {
            memory.closedAt = System.currentTimeMillis()
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    // Something was opened or searched: nothing to come back to
    fun finish() { memory.clear(); onClose() }
    fun launch(app: LaunchableApp) { memory.clear(); onLaunch(app) }

    val q = query.trim()
    val matches = remember(q, apps) {
        if (q.isEmpty()) emptyList()
        else apps.filter { matchesApp(it.label, q) } +
            apps.filter { !matchesApp(it.label, q) && it.label.contains(q, ignoreCase = true) }
    }
    val routeTo = remember(q, mode, apps) { route(q, mode, apps) }
    val haptics = rememberHaptics()
    // Web and Ask only show their one row; Auto shows everything with Enter's pick marked
    val showApps = mode == SearchMode.Auto
    val top = if (showApps) matches.firstOrNull() else null
    fun submit() {
        if (q.isEmpty()) return
        when (routeTo) {
            SearchRoute.App -> top?.let(::launch) ?: run { repo.webSearch(q); finish() }
            SearchRoute.Link -> { repo.openUrl(q); finish() }
            SearchRoute.Ask -> { repo.ask(q); finish() }
            SearchRoute.Web -> { repo.webSearch(q); finish() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
                .background(vita.veil)
                .clickable(remember { MutableInteractionSource() }, null, enabled = open, onClick = onClose),
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .graphicsLayer {
                    val p = progress()
                    translationY = lerp(-(Size.island + Spacing.s24).toPx(), 0f, p.coerceIn(0f, 1f))
                    alpha = (p * 2f).coerceIn(0f, 1f)
                    val s = lerp(0.92f, 1f, p.coerceIn(0f, 1f))
                    scaleX = s; scaleY = s
                },
        ) {
            SearchIsland(
                query = query,
                onQueryChange = { memory.query = it },
                mode = mode,
                onModeChange = { if (it != mode) haptics.perform(Haptic.Tick); memory.mode = it },
                onSubmit = ::submit,
                focusRequester = focus,
                placeholders = PLACEHOLDERS,
                autoPick = if (mode == SearchMode.Auto && q.isNotEmpty()) routeTo.icon else null,
                modifier = Modifier.padding(horizontal = Spacing.s12).padding(top = Spacing.s4),
                topHit = if (!showApps || q.isEmpty()) null else {
                    {
                        // The top hit slides up to the next app as the query changes
                        AnimatedContent(
                            targetState = top,
                            contentKey = { it?.key },
                            transitionSpec = {
                                (slideInVertically(motion.spring.firm.spec()) { it / 3 } + fadeIn(motion.tween(motion.duration.medium)))
                                    .togetherWith(slideOutVertically(motion.tween(motion.duration.short)) { -it / 3 } + fadeOut(motion.tween(motion.duration.short)))
                                    .using(SizeTransform(clip = false) { _, _ -> motion.spring.firm.spec() })
                            },
                            label = "top hit",
                        ) { app ->
                            if (app != null) {
                                val appActions = remember(app) { repo.actions(app) }
                                TopHit(
                                    face = SphereFace.Icon(app.icon),
                                    name = app.label,
                                    matched = if (app.label.startsWith(q, ignoreCase = true)) q.length else 0,
                                    onOpen = { launch(app) },
                                    actions = appActions.map { it.label to { it.run(); finish() } },
                                    enterHint = if (routeTo == SearchRoute.App) "↵ OPENS" else null,
                                )
                            }
                        }
                    }
                },
            )
            AnimatedVisibility(
                visible = open && q.isNotEmpty(),
                enter = expandVertically(motion.spring.firm.spec(), expandFrom = Alignment.Top),
                exit = shrinkVertically(motion.tween(motion.duration.short), shrinkTowards = Alignment.Top),
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s16).padding(top = Spacing.s14, bottom = Spacing.s24),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s14),
                ) {
                    val more = if (showApps) matches.drop(1).take(3) else emptyList()
                    if (more.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                            more.forEachIndexed { i, app ->
                                key(app.key) {
                                    Pop(i, Modifier.weight(1f, fill = false)) {
                                        GlassPill(onClick = { launch(app) }) {
                                            Sphere(SphereFace.Icon(app.icon), Size.sphereSmall)
                                            BasicText(app.label, style = type.body.copy(color = vita.ink, fontWeight = type.query.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Section(visible = mode != SearchMode.Web, index = 1, key = mode) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                            SectionCaption("Ask", Modifier.padding(horizontal = Spacing.s14))
                            AskCard(prompt = q, detail = "Opens your assistant", onClick = { repo.ask(q); finish() }, enter = routeTo == SearchRoute.Ask)
                        }
                    }
                    Section(visible = mode != SearchMode.Ask, index = 2, key = mode) {
                        Column(Modifier.padding(horizontal = Spacing.s8)) {
                            SectionCaption("Web", Modifier.padding(horizontal = Spacing.s6, vertical = Spacing.s2))
                            AnimatedVisibility(
                                routeTo == SearchRoute.Link,
                                enter = expandVertically(motion.spring.firm.spec()),
                                exit = shrinkVertically(motion.tween(motion.duration.short)),
                            ) { WebRow("Open $q", onClick = { repo.openUrl(q); finish() }, icon = Mdi.web, enter = true) }
                            WebRow(q, onClick = { repo.webSearch(q); finish() }, enter = routeTo == SearchRoute.Web)
                        }
                    }
                }
            }
        }
    }
}

private val PLACEHOLDERS = listOf("Search apps", "Ask anything", "Open a website", "Search the web")

/** The glyph Auto shows in the switch for what it picked. */
private val SearchRoute.icon get() = when (this) {
    SearchRoute.App -> Mdi.apps
    SearchRoute.Link -> Mdi.web
    SearchRoute.Web -> Mdi.magnify
    SearchRoute.Ask -> Mdi.creation
}

/**
 * Fades and rises in after [index] × 45 ms on the firm spring, again whenever [key] changes.
 * ModulateAlpha keeps the cards' shadows from being clipped while they fade.
 */
@Composable
private fun Appear(index: Int, key: Any?, content: @Composable () -> Unit) {
    val motion = Phone2.motion
    val a = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { delay(index * STAGGER_MS); a.animateTo(1f, motion.spring.firm.spec()) }
    Box(
        Modifier.graphicsLayer {
            alpha = a.value.coerceIn(0f, 1f)
            translationY = (1f - a.value) * Spacing.s24.toPx()
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    ) { content() }
}

/** A results section that folds in and out with the mode, and staggers in when it appears. */
@Composable
private fun Section(visible: Boolean, index: Int, key: Any?, content: @Composable () -> Unit) {
    val motion = Phone2.motion
    AnimatedVisibility(
        visible,
        enter = expandVertically(motion.spring.firm.spec(), expandFrom = Alignment.Top),
        exit = shrinkVertically(motion.spring.firm.spec(), shrinkTowards = Alignment.Top),
    ) { Appear(index, key, content) }
}

/** App pills pop in one after another on the bouncy spring. */
@Composable
private fun Pop(index: Int, modifier: Modifier, content: @Composable () -> Unit) {
    val motion = Phone2.motion
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(index * STAGGER_MS); a.animateTo(1f, motion.spring.bouncy.spec()) }
    Box(
        modifier.graphicsLayer {
            val v = a.value
            alpha = v.coerceIn(0f, 1f)
            scaleX = lerp(0.7f, 1f, v); scaleY = scaleX
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    ) { content() }
}

private const val STAGGER_MS = 45L
