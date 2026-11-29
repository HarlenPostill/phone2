package hrln.interactive.phone2.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.style.TextOverflow
import hrln.interactive.phone2.designsystem.GradientPair
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing

// The PS3-style wallpaper: a slow ribbon of thin lines over a pastel gradient, with soft bokeh.
// Lengths are fractions of the screen; the drift loops seamlessly every `motion/duration/ambient`.

private class Bokeh(val x: Float, val y: Float, val r: Float, val alpha: Float)

// Centres and radii as fractions of width / height / width (from the design file's 393 × 852 art)
private val BOKEH = listOf(
    Bokeh(0.13f, 0.27f, 0.28f, 0.35f), Bokeh(0.87f, 0.14f, 0.2f, 0.45f),
    Bokeh(0.86f, 0.81f, 0.33f, 0.3f), Bokeh(0.17f, 0.79f, 0.09f, 0.5f),
)
private const val LINES = 9
private const val TAU = 6.2831855f

/**
 * The Vita wallpaper, after the PS3 home screen: a [colors] gradient, soft white bokeh and a ribbon
 * of thin waves that drifts on its own and moves with [scroll] (pages swiped, fractional). Both
 * lambdas are read while drawing, so swiping and the drift redraw without recomposing.
 */
@Composable
fun VitaWallpaper(colors: () -> GradientPair, scroll: () -> Float, modifier: Modifier = Modifier, moving: Boolean = true) {
    val rim = vita.rim
    val ink = vita.ink
    val motion = Phone2.motion
    // [moving] off (Settings › Look) holds the waves still; they still follow swipes
    // (read while drawing, so the drift only redraws)
    val drift: androidx.compose.runtime.State<Float> = if (moving) {
        rememberInfiniteTransition(label = "wallpaper").animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(motion.duration.ambient, easing = LinearEasing), RepeatMode.Restart),
            label = "drift",
        )
    } else androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val t by drift
    Canvas(modifier) {
        val g = colors()
        drawRect(Brush.verticalGradient(listOf(g.start, g.end)))
        val w = size.width
        val h = size.height
        val shift = scroll() * w * Size.wallpaperParallax

        // Bokeh drift slower than the waves, and wrap around the screen
        BOKEH.forEach { b ->
            val r = b.r * w
            val span = w + 2 * r
            val x = ((b.x * w - shift * 0.6f + r) % span + span) % span - r
            drawCircle(rim, radius = r, center = Offset(x, b.y * h), alpha = b.alpha)
        }

        val theta = TAU * t
        val k1 = TAU / (w * 1.7f)
        val k2 = TAU / (w * 0.9f)
        val k3 = TAU / (w * 2.6f)
        val cy = h * 0.6f
        val amp = h * 0.045f
        val spread = h * 0.07f
        fun y(x: Float, u: Float): Float {
            val sx = x + shift
            return cy +
                amp * kotlin.math.sin(k1 * sx + theta) * (1f + 0.5f * u) +
                amp * 0.6f * kotlin.math.sin(k2 * sx - 2 * theta + u * 1.3f) +
                u * spread * (0.6f + 0.4f * kotlin.math.sin(k3 * sx + theta))
        }
        val step = w / 48f
        fun line(u: Float) = Path().apply {
            moveTo(0f, y(0f, u))
            var x = step
            while (x <= w + step) { lineTo(x, y(x, u)); x += step }
        }
        // Soft glow band between the outer lines, then the lines
        val top = line(-0.5f)
        val band = Path().apply {
            addPath(top)
            var x = w + step
            while (x >= 0f) { lineTo(x, y(x, 0.5f)); x -= step }
            close()
        }
        drawPath(band, rim, alpha = 0.16f)
        val tint = lerp(g.end, ink, 0.18f)
        repeat(LINES) { i ->
            val u = i / (LINES - 1f) - 0.5f
            val edge = 1f - kotlin.math.abs(u) * 1.2f
            drawPath(line(u), if (i % 3 == 1) tint else rim, alpha = 0.35f + 0.5f * edge, style = Stroke(1f + 1.4f * edge))
        }
    }
}

/**
 * Now Playing strip (Components › Now playing strip): the live item on a space page, 72 tall, a
 * 52 sphere, the "NOW PLAYING" caption in `vita/listenAccent`, and a `vita/play` button.
 */
@Composable
fun LiveStrip(
    face: SphereFace,
    caption: String,
    title: String,
    detail: String,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = Phone2.type.vita
    val shape = RoundedCornerShape(Size.liveStrip / 2)
    Row(
        modifier
            .fillMaxWidth()
            .height(Size.liveStrip)
            .glass(shape, vita.nowPlaying.brush, vita, dropY = Spacing.s8, dropBlur = Spacing.s24, drop = vita.listenAccent.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(start = Spacing.s10, end = Spacing.s14),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Sphere(face, Size.sphereLarge)
        Column(Modifier.weight(1f)) {
            BasicText(caption.uppercase(), style = type.caption.copy(color = vita.listenAccent))
            BasicText(title, style = type.item.copy(color = vita.ink, fontWeight = type.label.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(detail, style = type.body.copy(color = vita.mute), maxLines = 1)
        }
        Box(
            Modifier
                .size(Size.sphere)
                .dropShadow(CircleShape, Shadow(radius = Spacing.s10, color = vita.play.end.copy(alpha = 0.35f), offset = down(Spacing.s2 + Size.rimThin)))
                .glass(CircleShape, vita.play.brush, vita, dropY = Spacing.s2, dropBlur = Spacing.s2)
                .clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) { Glyph(Mdi.play, vita.rim, Size.icon + Spacing.s2) }
    }
}
