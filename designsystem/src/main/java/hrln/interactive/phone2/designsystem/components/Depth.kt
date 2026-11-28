package hrln.interactive.phone2.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.VitaColors

// The depth recipes from the Foundations board (SHAPE + DEPTH). Every number is a token or a
// ratio of the sphere's diameter `d`, as in the design file.

/**
 * Sphere depth: drop `vita/shadow/bubble` (y d/11, blur d/6), inner bounce light at the bottom
 * (y −d/28, blur d/14) and a dark core (y −d/14, blur d/8.4). Big bubbles (84) use exactly the
 * Foundations numbers: y 7.6 / blur 14, bounce y −3 / blur 6, core y −6 / blur 10.
 */
fun Modifier.sphereDepth(d: Dp, vita: VitaColors, drop: Color = vita.shadow.bubble): Modifier = this
    .dropShadow(CircleShape, Shadow(radius = d / 6, color = drop, offset = down(d / 11)))

/** The inner lights of a sphere, drawn over its face. */
fun Modifier.sphereLights(d: Dp, vita: VitaColors): Modifier = this
    .innerShadow(CircleShape, Shadow(radius = d / 14, color = vita.light.bounce, offset = down(-d / 28)))
    .innerShadow(CircleShape, Shadow(radius = d / 8.4f, color = vita.light.core, offset = down(-d / 14)))

/** Small spheres (28–52) light from the top instead: a white shine (y d·0.1, blur d·0.12). */
fun Modifier.smallSphereLights(d: Dp, vita: VitaColors): Modifier = this
    .innerShadow(CircleShape, Shadow(radius = d * 0.12f, color = vita.light.shine, offset = down(d * 0.1f)))
    .innerShadow(CircleShape, Shadow(radius = d * 0.1f, color = vita.light.core, offset = down(-d * 0.06f)))

/** A vertical-only shadow offset (the design's shadows never move sideways). */
internal fun down(y: Dp) = DpOffset(Dp.Hairline, y)

/**
 * Glass: `vita/glass` (or another) gradient, 1 px white rim, a 1.5 px top shine and a soft blue
 * drop (`vita/shadow/glass`).
 */
fun Modifier.glass(
    shape: Shape,
    brush: Brush,
    vita: VitaColors,
    dropY: Dp = Spacing.s4,
    dropBlur: Dp = Spacing.s12,
    drop: Color = vita.shadow.glass,
    rim: Color = vita.rim,
): Modifier = this
    .dropShadow(shape, Shadow(radius = dropBlur, color = drop, offset = down(dropY)))
    .background(brush, shape)
    .innerShadow(shape, Shadow(radius = Dp.Hairline, color = vita.rim, offset = down(Size.rimThin * 1.5f)))
    .border(Size.rimThin, rim, shape)

/** An mdi glyph tinted with a token colour. */
@Composable
fun Glyph(icon: ImageVector, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Image(icon, contentDescription = null, colorFilter = ColorFilter.tint(tint), modifier = modifier.size(size))
}

/** Shorthand for the theme's Vita palette inside components. */
internal val vita: VitaColors @Composable get() = Phone2.vita
