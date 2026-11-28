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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.style.TextOverflow
import hrln.interactive.phone2.designsystem.GradientPair
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing

// The wallpaper artwork is drawn in the design file's 393 × 852 artboard units and scaled to the
// screen, so the numbers below are artwork coordinates, not layout.
private const val ART_W = 393f
private const val ART_H = 852f

private class Bokeh(val x: Float, val y: Float, val d: Float, val alpha: Float)

private val BOKEH = listOf(Bokeh(-60f, 120f, 220f, 0.35f), Bokeh(260f, 40f, 160f, 0.45f), Bokeh(210f, 560f, 260f, 0.3f), Bokeh(30f, 640f, 70f, 0.5f))

private class Wave(val y: Float, val d: List<Float>, val strokeArt: Float, val alpha: Float, val tinted: Boolean)

// "M0 a C b c, d e, f g S h i, 393 j" from the drawing script, offset by the wave frame's y
private val WAVES = listOf(
    Wave(430f, listOf(0f, 90f, 90f, 20f, 200f, 140f, 290f, 60f, 380f, 30f, 393f, 50f), 2f, 0.9f, false),
    Wave(450f, listOf(0f, 60f, 110f, 130f, 210f, 10f, 300f, 80f, 370f, 100f, 393f, 90f), 1.5f, 0.55f, true),
    Wave(470f, listOf(0f, 110f, 120f, 60f, 220f, 130f, 320f, 50f, 375f, 60f, 393f, 70f), 1.2f, 0.7f, false),
)

/** The Vita wallpaper: a `vita/wallpaper…` gradient, soft white bokeh and three thin PS3-style waves. */
@Composable
fun VitaWallpaper(gradient: GradientPair, modifier: Modifier = Modifier) {
    val rim = vita.rim
    val wave = vita.wave
    Canvas(modifier) {
        drawRect(gradient.brush)
        val sx = size.width / ART_W
        val sy = size.height / ART_H
        scale(sx, sy, pivot = Offset.Zero) {
            BOKEH.forEach { drawCircle(rim, radius = it.d / 2, center = Offset(it.x + it.d / 2, it.y + it.d / 2), alpha = it.alpha) }
            WAVES.forEach { w ->
                val v = w.d
                val path = Path().apply {
                    moveTo(v[0], w.y + v[1])
                    cubicTo(v[2], w.y + v[3], v[4], w.y + v[5], v[6], w.y + v[7])
                    // S: reflect the previous control point
                    val rx = 2 * v[6] - v[4]
                    val ry = 2 * (w.y + v[7]) - (w.y + v[5])
                    cubicTo(rx, ry, v[8], w.y + v[9], v[10], w.y + v[11])
                }
                drawPath(path, if (w.tinted) wave else rim, alpha = w.alpha, style = Stroke(w.strokeArt))
            }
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
