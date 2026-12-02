package hrln.interactive.phone2.designsystem

import androidx.compose.ui.unit.dp

// Mirrors design/tokens/Size.tokens.json (`size/*`): component sizes and the home layout numbers
// from design/specs/home.md. Vertical positions are measured from the bottom of the category bar.
object Size {
    val screenRadius = 44.dp
    val bubble = 84.dp
    val bubbleRim = 3.dp
    val bubbleRowPitch = 100.dp
    val bubbleColumnPitch = 114.dp
    val focusRing = 3.dp
    val focusGap = 7.dp
    val badge = 26.dp
    val badgeRim = 2.dp
    val tagWidth = 44.dp
    val tagHeight = 20.dp
    val sphere = 40.dp
    val sphereSmall = 28.dp
    val sphereLarge = 52.dp
    val sphereHero = 112.dp
    val rimThin = 1.dp
    val pill = 40.dp
    val pillSmall = 36.dp
    val countHeight = 18.dp
    val categoryBar = 44.dp
    val icon = 18.dp
    val iconSmall = 16.dp
    val pageDot = 6.dp
    val pageDotOn = 22.dp
    val pageDotsEdge = 17.dp
    val gridTop = 28.dp
    val gridTopUnread = 82.dp
    val gridTopSpace = 110.dp
    val notificationRow = 64.dp
    const val sheetRowsVisible = 3.5f
    val unreadDot = 8.dp
    val scrollThumb = 3.dp
    val handle = 40.dp
    val handleHeight = 5.dp
    val island = 164.dp
    val islandRadius = 34.dp
    val cardRadius = 32.dp
    val topHitRadius = 28.dp
    val liveStrip = 72.dp
    val homeIndicator = 4.dp
    val pullThreshold = 88.dp

    // App space · Orbit (design/specs/app-space.md)
    val orbitBubble = 100.dp
    val orbitSphere = 56.dp
    val orbitSpread = 108.dp
    val orbitRise = 78.dp
    val orbitDrop = 86.dp

    // Launcher settings (design/specs/settings.md)
    val toggleWidth = 44.dp
    val toggleHeight = 26.dp
    val toggleKnob = 20.dp
    val settingsRow = 52.dp
    val settingsRadius = 24.dp

    // Onboarding (design/specs/onboarding.md)
    val button = 52.dp
    val arrivalDrop = 160.dp
    val fingerGhost = 44.dp

    /** How far the wallpaper moves per category page, as a fraction of the screen width. */
    const val wallpaperParallax = 0.35f

    // Tilt shine (design/specs/motion.md › Tilt shine): fractions of a sphere's diameter at full tilt
    /** How far the gloss and the specular spot slide. */
    const val tiltGloss = 0.16f

    /** How far the face rolls the other way under the glass. */
    const val tiltRoll = 0.04f

    /** How far the face turns in 3D, in degrees. */
    const val tiltTurn = 8f

    // Pool (design/specs/pool.md)
    /** The balls' scale from a home bubble (84 → 40). */
    const val poolZoom = 0.48f

    /** Let go of a pinch below this scale and the table opens. */
    const val poolPinch = 0.8f
    val poolRail = 20.dp
    val poolCushion = 10.dp
    val poolTopRail = 56.dp
    val poolPocket = 58.dp
    val poolPocketSide = 50.dp
    val poolCue = 340.dp
    val poolCueTip = 7.dp
    val poolCueButt = 15.dp
    val poolMeter = 44.dp
    val poolMeterHeight = 200.dp
}
