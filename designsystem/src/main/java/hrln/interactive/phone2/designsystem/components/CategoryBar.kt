package hrln.interactive.phone2.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing

/** One category in the bar. [count] shows on Unread (hidden at 0). */
data class CategoryItem(val label: String, val icon: ImageVector, val count: Int? = null)

/**
 * Category bar (Components › Category bar): the current category is a white glossy pill (40) with
 * its icon, label and count; the others are glass circles (36), and Unread is a small pill that
 * always shows its count. The pill's width follows the gentle spring as the selection moves.
 */
@Composable
fun CategoryBar(
    items: List<CategoryItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(Size.categoryBar),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { i, item -> CategoryChip(item, i == selected) { onSelect(i) } }
    }
}

@Composable
private fun CategoryChip(item: CategoryItem, on: Boolean, onClick: () -> Unit) {
    val motion = Phone2.motion
    val type = Phone2.type.vita
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) motion.pressedScale.pill else 1f, motion.spring.bouncy.spec(), label = "chip press")
    val height by animateDpAsState(if (on) Size.pill else Size.pillSmall, motion.spring.gentle.spec(), label = "chip height")
    val count = item.count ?: 0
    val shape = RoundedCornerShape(height / 2)
    val chip = Modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .height(height)
        .widthIn(min = Size.pillSmall)
        .then(
            if (on) Modifier.glass(shape, vita.pillOn.brush, vita, dropY = Spacing.s4, dropBlur = Spacing.s12)
            else Modifier.glass(shape, vita.pillOff.brush, vita, dropY = Dp.Hairline, dropBlur = Dp.Hairline, rim = vita.rim.copy(alpha = 0.8f)),
        )
        .clickable(interaction, indication = null, role = Role.Tab, onClickLabel = item.label, onClick = onClick)
        .animateContentSize(motion.spring.gentle.spec())
    Row(
        chip.padding(horizontal = if (on) Spacing.s14 else if (count > 0) Spacing.s10 else Dp.Hairline),
        horizontalArrangement = Arrangement.spacedBy(if (on) Spacing.s6 else Spacing.s4, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(item.icon, if (on) vita.accent else vita.ink, if (on) Size.icon else Size.iconSmall)
        LabelSlot(on) { BasicText(item.label, style = type.label.copy(color = vita.accent)) }
        if (count > 0) {
            if (on) CountPill(count) else RollingCount(count, type.badge.copy(color = vita.accent))
        }
    }
}

@Composable
private fun RowScope.LabelSlot(visible: Boolean, content: @Composable () -> Unit) {
    val motion = Phone2.motion
    AnimatedVisibility(
        visible,
        enter = expandHorizontally(motion.spring.gentle.spec()) + fadeIn(motion.tween(motion.duration.short)),
        exit = shrinkHorizontally(motion.spring.gentle.spec()) + fadeOut(motion.tween(motion.duration.short)),
    ) { content() }
}

/** The count inside the selected Unread pill (18 tall, `vita/badge`). */
@Composable
fun CountPill(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(Size.countHeight)
            .widthIn(min = Size.countHeight)
            .background(vita.badge.brush, CircleShape)
            .padding(horizontal = Spacing.s6),
        contentAlignment = Alignment.Center,
    ) { RollingCount(count, Phone2.type.vita.count.copy(color = vita.rim)) }
}

/**
 * Page dots (Components › Page dots): a column on the right edge; the current page is a 22-tall
 * accent pill. [position] is fractional (page + offset) so the pill stretches between dots as you
 * drag, then settles with the page's firm spring.
 */
@Composable
fun PageDots(count: Int, position: Float, modifier: Modifier = Modifier) {
    if (count < 2) return
    Column(modifier.width(Size.pageDot), verticalArrangement = Arrangement.spacedBy(Spacing.s8), horizontalAlignment = Alignment.CenterHorizontally) {
        repeat(count) { i ->
            val near = (1f - kotlin.math.abs(position - i)).coerceIn(0f, 1f)
            Box(
                Modifier
                    .width(Size.pageDot)
                    .height(Size.pageDot + (Size.pageDotOn - Size.pageDot) * near)
                    .background(
                        androidx.compose.ui.graphics.lerp(vita.ink.copy(alpha = 0.22f), vita.accent, near),
                        CircleShape,
                    ),
            )
        }
    }
}

/**
 * Glass pill (Components › Glass pill): `vita/glass`, white rim and shine. Holds a sphere and a
 * label in search, or an icon and label for "Mark all read".
 */
@Composable
fun GlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val motion = Phone2.motion
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) motion.pressedScale.pill else 1f, motion.spring.bouncy.spec(), label = "pill press")
    val shape = CircleShape
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .glass(shape, vita.glass.brush, vita, dropY = Spacing.s2 + Size.rimThin, dropBlur = Spacing.s10)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(start = Spacing.s4, end = Spacing.s12, top = Spacing.s4, bottom = Spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6 + Size.rimThin),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A round glass icon chip (the web rows' "G", 32). */
@Composable
fun GlassIcon(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = Size.pillSmall - Spacing.s4) {
    Box(
        modifier.size(size).glass(CircleShape, vita.pillOn.brush, vita, dropY = Spacing.s2, dropBlur = Spacing.s6),
        contentAlignment = Alignment.Center,
    ) { Glyph(icon, vita.accent, Size.iconSmall) }
}
