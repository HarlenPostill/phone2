package hrln.interactive.phone2.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

// Mirrors design/tokens/Motion.tokens.json (`motion/*`) and the Motion number variables in
// phone2.fig. Which interaction uses which token: design/specs/motion.md.

/** `motion/spring/<name>/{dampingRatio,stiffness}`. */
@Immutable
data class SpringToken(val dampingRatio: Float, val stiffness: Float) {
    fun <T> spec(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio, stiffness, visibilityThreshold)
}

@Immutable
data class Durations(
    val short: Int = 150,
    val medium: Int = 300,
    val long: Int = 500,
    /** One loop of the wallpaper waves drifting. */
    val ambient: Int = 24000,
)

@Immutable
data class Easings(
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    val emphasized: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f),
    val decelerate: Easing = CubicBezierEasing(0f, 0f, 0f, 1f),
)

@Immutable
data class Springs(
    /** Bubbles: press, badges, counts, the caught-up sphere. */
    val bouncy: SpringToken = SpringToken(dampingRatio = 0.5f, stiffness = 400f),
    /** Sheets and pages: category pager, vertical page snap, reverse sheet, search island. */
    val firm: SpringToken = SpringToken(dampingRatio = 0.86f, stiffness = 500f),
    /** Layout: category pill width, content resizing. */
    val gentle: SpringToken = SpringToken(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 200f),
)

@Immutable
data class PressedScale(val bubble: Float = 0.9f, val pill: Float = 0.96f)

@Immutable
data class Phone2Motion(
    val duration: Durations = Durations(),
    val easing: Easings = Easings(),
    val spring: Springs = Springs(),
    val pressedScale: PressedScale = PressedScale(),
) {
    /** A tween from the duration and easing tokens. */
    fun <T> tween(durationMillis: Int = duration.medium, easing: Easing = this.easing.standard): FiniteAnimationSpec<T> =
        androidx.compose.animation.core.tween(durationMillis, easing = easing)
}

val LocalPhone2Motion = staticCompositionLocalOf { Phone2Motion() }
