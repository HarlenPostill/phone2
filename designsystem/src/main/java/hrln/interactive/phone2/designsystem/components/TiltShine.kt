package hrln.interactive.phone2.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeomSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import hrln.interactive.phone2.designsystem.GradientPair
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Tilt

// Tilt shine (design/specs/motion.md › Tilt shine): spheres read as glossy balls under a fixed light.
// Tilting the phone slides the reflection across the glass and rolls the face a little the other
// way, like the PS Vita's home bubbles. Every read of the tilt happens while drawing, so a sensor
// update redraws the spheres without recomposing them.

/** The face under the glass: rolls against the reflection and turns a few degrees in 3D. */
internal fun Modifier.faceRoll(tilt: Tilt?): Modifier = if (tilt == null) this else graphicsLayer {
    val h = tilt.highlight
    // Slightly over-scaled so the rolled face never shows the rim's white behind it
    val over = 1f + Size.tiltRoll * 2f
    scaleX = over
    scaleY = over
    translationX = -h.x * size.width * Size.tiltRoll
    translationY = -h.y * size.height * Size.tiltRoll
    rotationY = h.x * Size.tiltTurn
    rotationX = h.y * Size.tiltTurn
    cameraDistance = 12f * density
}

/**
 * The bubble's crescent gloss (x .2d, y .07d, .6d × .34d, `vita/gloss`). With [tilt], it slides by
 * `size/tiltGloss` and a specular spot rides on it; without, it's the still crescent from the fig.
 */
internal fun Modifier.tiltGloss(gloss: GradientPair, light: Color, core: Color, tilt: Tilt?): Modifier = drawBehind {
    val h = tilt?.highlight ?: Offset.Zero
    val w = size.width
    val travel = w * Size.tiltGloss
    if (tilt != null) terminator(core, h, travel)
    val topLeft = Offset(w * 0.2f + h.x * travel, size.height * 0.07f + h.y * travel * 0.7f)
    val oval = GeomSize(w * 0.6f, size.height * 0.34f)
    drawOval(
        Brush.verticalGradient(listOf(gloss.start, gloss.end), startY = topLeft.y, endY = topLeft.y + oval.height),
        topLeft, oval,
    )
    if (tilt != null) specular(light, h, w * 0.36f, size.height * 0.22f, w * 0.1f, travel * 1.6f)
}

/** Small spheres (28–52) only get the specular spot, near the top where their shine is. */
internal fun Modifier.tiltSpot(light: Color, core: Color, tilt: Tilt): Modifier = drawBehind {
    val w = size.width
    terminator(core, tilt.highlight, w * Size.tiltGloss)
    specular(light, tilt.highlight, w * 0.38f, size.height * 0.26f, w * 0.13f, w * Size.tiltGloss * 1.6f)
}

/**
 * The shade on the side away from the light (`vita/light/core`): a soft ring centred on the lit side,
 * so as the reflection slides one way the ball darkens on the other, even on white faces.
 */
private fun DrawScope.terminator(core: Color, h: Offset, travel: Float) {
    val c = Offset(size.width * 0.42f + h.x * travel * 1.6f, size.height * 0.36f + h.y * travel * 1.6f)
    val r = size.width * 0.85f
    drawRect(Brush.radialGradient(0.45f to core.copy(alpha = 0f), 1f to core.copy(alpha = core.alpha * 1.6f), center = c, radius = r))
}

/** A pool ball's hot spot (`vita/rim` white): a crisp core in a soft halo, moved by the tilt. */
private fun DrawScope.specular(light: Color, h: Offset, x: Float, y: Float, r: Float, travel: Float) {
    val c = Offset(x + h.x * travel, y + h.y * travel)
    drawCircle(
        Brush.radialGradient(listOf(light.copy(alpha = 0.55f), light.copy(alpha = 0f)), c, r * 2.2f),
        r * 2.2f, c,
    )
    drawCircle(
        Brush.radialGradient(0f to light.copy(alpha = 0.95f), 0.55f to light.copy(alpha = 0.85f), 1f to light.copy(alpha = 0f), center = c, radius = r),
        r, c,
    )
}
