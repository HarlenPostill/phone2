package hrln.interactive.phone2.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.Glyph
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace
import hrln.interactive.phone2.designsystem.components.glass
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.exp

// The first arrival after onboarding (design/specs/onboarding.md › First arrival): the bubbles
// drop into their slots from the bottom row up, badges pop on, the category chips pop in, then the
// page dots grow in. Everything reads one clock (ms since it started) while drawing.

/** The arrival's clock and what the grid tells it. Held by [HomeState]. */
class Arrival {
    val clock = Animatable(0f)

    /** Rows on the first page of the grid that's showing, for the per-row ticks. */
    var rows = 7
}

/** The arrival's clock while it plays (or waits to), else null: bubbles read it to drop in. */
val LocalArrival = staticCompositionLocalOf<Arrival?> { null }

object ArrivalTiming {
    const val START = 120f
    const val ROW = 70f
    const val COLUMN = 25f
    const val FALL = 420f
    const val CHIPS = 900f
    const val CHIP = 50f
    const val DOTS = 1300f
    const val END = 1700f

    /** When the bubble at [row] (of [rows], from the top) and column [k] starts falling. */
    fun drop(row: Int, rows: Int, k: Int) = START + (rows - 1 - row) * ROW + k * COLUMN

    /** When the bottom-up row [n] (0 = bottom) lands. */
    fun landing(n: Int) = START + n * ROW + FALL
}

/** A pop from 0 that overshoots and settles, like `spring/bouncy`, [ms] after it starts. */
fun pop(ms: Float): Float = if (ms <= 0f) 0f else 1f - exp(-ms / 90f) * cos(ms / 60f)

/** How squashed a landed bubble still is, [ms] after it touched down (0 = round). */
fun squash(ms: Float): Float = if (ms < 0f) 0f else 0.12f * exp(-ms / 110f) * cos(ms / 45f)

/**
 * The tutorial over the live Home (onboarding.md › Tutorial): a veil with the taught part cut out,
 * a finger ghost that shows the gesture, and a coach card with Skip. It takes no touches itself,
 * so the real gesture underneath moves it on. [step] 0 is swipe up, 1 is swipe sideways, 2 is pull
 * down to search, 3 is the "You're all set" toast.
 */
@Composable
fun TutorialOverlay(
    step: Int,
    barTop: Dp,
    navBottom: Dp,
    onSkip: () -> Unit,
    onToastDone: () -> Unit,
    /** The pinch step waits while search (opened by the step before) is still up. */
    paused: Boolean = false,
    /** How far a pinch has got: the pinch step's marks fade as the table comes in. */
    fade: () -> Float = { 0f },
) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    BackHandler(enabled = step < TOAST && !paused) { onSkip() }
    LaunchedEffect(step) {
        if (step == TOAST) {
            delay(TOAST_MS)
            onToastDone()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - fade() }) {
        val w = maxWidth
        val h = maxHeight
        val gridTop = barTop + Size.categoryBar
        // The page dots sit centred down the grid's right edge (Honeycomb.kt)
        val dotsCentre = gridTop + (h - gridTop) / 2
        val veil = vita.veil
        val teaching = step < TOAST && !paused

        AnimatedVisibility(teaching, enter = fadeIn(motion.tween(motion.duration.medium)), exit = fadeOut(motion.tween(motion.duration.medium))) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                drawRect(veil, alpha = VEIL_ALPHA)
                val r = CornerRadius(Size.pill.toPx() / 2)
                if (step == 0) {
                    val x = (w - Size.pageDotsEdge - Spacing.s20).toPx()
                    val top = (dotsCentre - Size.sphereHero).toPx()
                    drawRoundRect(veil, Offset(x, top), androidx.compose.ui.geometry.Size((Size.pageDotsEdge + Spacing.s16).toPx(), (Size.sphereHero * 2).toPx()), r, blendMode = BlendMode.Clear)
                } else if (step == 2 || step == PINCH) {
                    // Pull down and pinch: nothing to light, the whole page is the handle
                } else {
                    val x = Spacing.s6.toPx()
                    drawRoundRect(veil, Offset(x, (barTop - Spacing.s4).toPx()), androidx.compose.ui.geometry.Size(size.width - x * 2, (Size.categoryBar + Spacing.s8).toPx()), r, blendMode = BlendMode.Clear)
                }
            }
        }

        if (teaching && step == PINCH) {
            // Two fingers closing in on the bubbles
            FingerGhost(direction = Swipe.PinchIn, w = w, h = h)
            FingerGhost(direction = Swipe.PinchOut, w = w, h = h)
        } else if (teaching) FingerGhost(direction = when (step) { 0 -> Swipe.Up; 1 -> Swipe.Left; else -> Swipe.Down }, w = w, h = h)

        // Coach card or toast at the bottom
        // Above the keyboard: the toast shows over search, which may have it up
        Box(Modifier.align(Alignment.BottomCenter).imePadding().padding(bottom = navBottom + Spacing.s24, start = Spacing.s24, end = Spacing.s24)) {
            AnimatedVisibility(
                teaching,
                enter = slideInVertically(motion.spring.firm.spec()) { it / 2 } + fadeIn(motion.tween(motion.duration.medium)),
                exit = slideOutVertically(motion.spring.firm.spec()) { it / 2 } + fadeOut(motion.tween(motion.duration.short)),
            ) {
                val shape = RoundedCornerShape(Size.settingsRadius)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .glass(shape, vita.pillOn.brush, vita, dropY = Spacing.s8, dropBlur = Spacing.s24)
                        .padding(Spacing.s20),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s6),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText("${step + 1} OF $TOAST", style = type.caption.copy(color = vita.accent), modifier = Modifier.weight(1f))
                        BasicText("Skip", style = type.label.copy(color = vita.mute), modifier = Modifier.clip(CircleShape).clickable(onClick = onSkip).padding(Spacing.s4))
                    }
                    BasicText(
                        when (step) { 0 -> "Swipe up for more apps"; 1 -> "Swipe sideways between spaces"; 2 -> "Pull down to search"; else -> "Pinch in to play pool" },
                        style = type.heading.copy(color = vita.ink),
                    )
                    BasicText(
                        when (step) {
                            0 -> "Your apps are grouped vertically. Scroll past the end to go back to the top."
                            1 -> "All, Unread, then your spaces. Or tap a category up top to jump straight there."
                            2 -> "Drag down on your apps to find anything."
                            else -> "Your apps rack up on a pool table. Long-press the table to leave."
                        },
                        style = type.item.copy(color = vita.mute),
                    )
                }
            }
            AnimatedVisibility(
                step == TOAST,
                modifier = Modifier.align(Alignment.Center),
                enter = slideInVertically(motion.spring.bouncy.spec()) { it } + fadeIn(motion.tween(motion.duration.medium)),
                exit = slideOutVertically(motion.spring.firm.spec()) { -it } + fadeOut(motion.tween(motion.duration.medium)),
            ) {
                Row(
                    Modifier
                        .glass(CircleShape, vita.glass.brush, vita, dropY = Spacing.s8, dropBlur = Spacing.s24)
                        .padding(start = Spacing.s10, end = Spacing.s20, top = Spacing.s10, bottom = Spacing.s10),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s10),
                ) {
                    Sphere(SphereFace.Glyph(Mdi.checkBold, vita.success.brush), Size.pillSmall)
                    Column {
                        BasicText("You're all set", style = type.label.copy(color = vita.ink))
                        BasicText("Settings live in the Launcher settings app", style = type.body.copy(color = vita.mute))
                    }
                }
            }
        }
    }
}

/** PinchIn and PinchOut are the two fingers of a pinch: top right and bottom left, moving together. */
private enum class Swipe { Up, Left, Down, PinchIn, PinchOut }

/** A white finger ghost that slides up, right to left or down with a fading trail, every 1.6 s. */
@Composable
private fun FingerGhost(direction: Swipe, w: Dp, h: Dp) {
    val vita = Phone2.vita
    val loop = rememberInfiniteTransition(label = "finger")
    val t by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(GESTURE_MS, easing = LinearEasing), RepeatMode.Restart), label = "finger t")
    val ease = Phone2.motion.easing.standard
    // 0–.15 fade in, .15–.75 move, .75–1 fade out
    val move = ease.transform(((t - 0.15f) / 0.6f).coerceIn(0f, 1f))
    val alpha = when {
        t < 0.15f -> t / 0.15f
        t > 0.75f -> 1f - (t - 0.75f) / 0.25f
        else -> 1f
    }
    val d = Size.fingerGhost
    val from = when (direction) {
        Swipe.Up -> DpOffset(w / 2, h * 0.66f)
        Swipe.Left -> DpOffset(w * 0.78f, h * 0.46f)
        Swipe.Down -> DpOffset(w / 2, h * 0.3f)
        Swipe.PinchIn -> DpOffset(w * 0.76f, h * 0.26f)
        Swipe.PinchOut -> DpOffset(w * 0.24f, h * 0.56f)
    }
    val to = when (direction) {
        Swipe.Up -> DpOffset(w / 2, h * 0.4f)
        Swipe.Left -> DpOffset(w * 0.22f, h * 0.46f)
        Swipe.Down -> DpOffset(w / 2, h * 0.56f)
        Swipe.PinchIn -> DpOffset(w * 0.58f, h * 0.36f)
        Swipe.PinchOut -> DpOffset(w * 0.42f, h * 0.46f)
    }
    val at = DpOffset(from.x + (to.x - from.x) * move, from.y + (to.y - from.y) * move)
    val accent = vita.accent
    // Trail from where it started to the finger
    Canvas(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }) {
        val a = Offset(from.x.toPx(), from.y.toPx())
        val b = Offset(at.x.toPx(), at.y.toPx())
        drawLine(
            Brush.linearGradient(listOf(accent.copy(alpha = 0f), accent.copy(alpha = 0.3f)), a, b),
            a, b, strokeWidth = (d - Spacing.s16).toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
    Box(
        Modifier
            .offset { IntOffset((at.x - d / 2).roundToPx(), (at.y - d / 2).roundToPx()) }
            .size(d)
            .graphicsLayer { this.alpha = alpha }
            .dropShadow(CircleShape, Shadow(radius = Spacing.s16, color = vita.shadow.glass, offset = DpOffset(Dp.Hairline, Spacing.s6)))
            .background(vita.rim, CircleShape),
    )
    // The direction, ahead of where the finger starts (a pinch's fingers show it themselves)
    val arrowAt = when (direction) {
        Swipe.Up -> DpOffset(w / 2, to.y - Spacing.s32)
        Swipe.Left -> DpOffset(to.x - Spacing.s32, to.y)
        Swipe.Down -> DpOffset(w / 2, to.y + Spacing.s32)
        Swipe.PinchIn, Swipe.PinchOut -> return
    }
    Box(
        Modifier
            .offset { IntOffset((arrowAt.x - Size.pill / 2).roundToPx(), (arrowAt.y - Size.pill / 2).roundToPx()) }
            .size(Size.pill)
            .graphicsLayer { this.alpha = (move * 1.4f).coerceAtMost(1f) * alpha },
        contentAlignment = Alignment.Center,
    ) {
        val glyph = when (direction) { Swipe.Up -> Mdi.chevronDoubleUp; Swipe.Left -> Mdi.chevronDoubleLeft; else -> Mdi.chevronDoubleDown }
        Glyph(glyph, vita.accent, Size.pillSmall)
    }
}

/** The step that's the "You're all set" toast; the ones before it are taught. */
private const val TOAST = 4

/** The last taught step: pinch in to play pool. */
private const val PINCH = 3
private const val VEIL_ALPHA = 0.72f
private const val GESTURE_MS = 1600
private const val TOAST_MS = 2000L
