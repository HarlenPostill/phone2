package hrln.interactive.phone2.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import hrln.interactive.phone2.designsystem.Spacing
import kotlin.math.ceil

/**
 * Scrolling under a header (Foundations › Under a header): content that moves up into the top
 * [band] isn't cut off at a hard edge. Over the last [fade] of the band it crossfades into a
 * blurred copy of itself ([radius]), and the blur thins out towards the top, so it reads as
 * frosted glass behind the header. Below the band the content is drawn as is.
 */
fun Modifier.edgeBlur(band: Dp, fade: Dp = Spacing.s24, radius: Dp = Spacing.s12): Modifier = composed {
    val content = rememberGraphicsLayer()
    val sharp = rememberGraphicsLayer()
    val blurred = rememberGraphicsLayer()
    val soft = rememberGraphicsLayer()
    drawWithContent {
        val h = band.toPx()
        if (h <= 0f || size.height <= 0f) {
            drawContent()
            return@drawWithContent
        }
        val f = fade.toPx().coerceAtMost(h)
        val r = radius.toPx()
        val full = IntSize(size.width.toInt(), size.height.toInt())
        val top = IntSize(size.width.toInt(), ceil(h).toInt().coerceAtMost(full.height))
        content.record(full) { this@drawWithContent.drawContent() }

        // The band, blurred, fading in from the top and out where the content turns sharp
        blurred.renderEffect = BlurEffect(r, r, TileMode.Decal)
        blurred.clip = true
        blurred.record(top) { drawLayer(content) }
        soft.compositingStrategy = CompositingStrategy.Offscreen
        soft.record(top) {
            drawLayer(blurred)
            drawRect(
                Brush.verticalGradient(0f to Color.Transparent, (h - f) / h to Color.Black, 1f to Color.Transparent, endY = h),
                blendMode = BlendMode.DstIn,
            )
        }
        drawLayer(soft)

        // The content itself, gone above the band and faded in across its last [fade]
        sharp.compositingStrategy = CompositingStrategy.Offscreen
        sharp.record(full) {
            drawLayer(content)
            drawRect(
                Brush.verticalGradient(0f to Color.Transparent, ((h - f) / size.height) to Color.Transparent, (h / size.height) to Color.Black, endY = size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        drawLayer(sharp)
    }
}
