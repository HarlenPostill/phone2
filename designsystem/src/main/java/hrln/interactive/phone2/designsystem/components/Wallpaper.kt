package hrln.interactive.phone2.designsystem.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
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

// The PS3-style wallpaper. On Android 13+ it's the XMB wave as a shader: two translucent silk sheets
// that twist and fold over each other, glowing hairline edges, a haze along the wave and sparkles
// drifting through it. Before 13 it falls back to a ribbon of thin lines with soft bokeh. Lengths are
// fractions of the screen; the drift loops seamlessly every `motion/duration/ambient`.

/**
 * The Vita wallpaper, after the PS3 home screen: a [colors] gradient with the XMB wave across it,
 * drifting on its own and moving with [scroll] (pages swiped, fractional). Both lambdas are read while
 * drawing, so swiping and the drift redraw without recomposing. [moving] off (Settings › Look) holds
 * the wave still; it still follows swipes.
 */
@Composable
fun VitaWallpaper(colors: () -> GradientPair, scroll: () -> Float, modifier: Modifier = Modifier, moving: Boolean = true) {
    val motion = Phone2.motion
    val drift: androidx.compose.runtime.State<Float> = if (moving) {
        rememberInfiniteTransition(label = "wallpaper").animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(motion.duration.ambient, easing = LinearEasing), RepeatMode.Restart),
            label = "drift",
        )
    } else androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) XmbWave(colors, scroll, { drift.value }, modifier)
    else LineWave(colors, scroll, { drift.value }, modifier)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun XmbWave(colors: () -> GradientPair, scroll: () -> Float, t: () -> Float, modifier: Modifier) {
    val rim = vita.rim
    val ink = vita.ink
    val shader = androidx.compose.runtime.remember { RuntimeShader(XMB_WAVE) }
    Canvas(modifier) {
        val g = colors()
        shader.setFloatUniform("res", size.width, size.height)
        shader.setFloatUniform("theta", TAU * t())
        shader.setFloatUniform("shift", scroll() * size.width * Size.wallpaperParallax)
        shader.setFloatUniform("px", density)
        shader.setColorUniform("top", g.start.toArgb())
        shader.setColorUniform("bottom", g.end.toArgb())
        shader.setColorUniform("glow", rim.toArgb())
        // The silk's underside: the gradient's deep end, a touch toward ink
        shader.setColorUniform("shade", lerp(g.end, ink, 0.22f).toArgb())
        drawRect(ShaderBrush(shader))
    }
}

/**
 * The XMB wave (AGSL). Every motion term turns a whole number of times per loop (θ, 2θ, −θ), so the
 * drift repeats seamlessly. Units: `px` is one dp in pixels.
 */
private const val XMB_WAVE = """
uniform float2 res;
uniform float theta;
uniform float shift;
uniform float px;
layout(color) uniform half4 top;
layout(color) uniform half4 bottom;
layout(color) uniform half4 glow;
layout(color) uniform half4 shade;

const float TAU = 6.2831853;

// Where a sheet runs, and how wide it is: signed, so the sheet twists and folds over itself
float center(float x, float i) {
    float u = x / res.x;
    return res.y * (0.6 + 0.012 * i)
        + res.y * 0.032 * (sin(u * TAU * 0.4 + theta + i * 2.3) + 0.5 * sin(u * TAU * 0.85 - 2.0 * theta + i * 1.1));
}
float halfWidth(float x, float i) {
    float u = x / res.x;
    float dir = i > 0.5 ? -1.0 : 1.0;
    return res.y * 0.05 * sin(u * TAU * (0.5 + 0.15 * i) + dir * theta + i * 1.9 + 0.6);
}

// x: light added (glow white), y: the silk's shaded underside
float2 sheet(float2 p, float i) {
    float x = p.x + shift * (1.0 + 0.25 * i);
    float c = center(x, i);
    float hw = halfWidth(x, i);
    float a = abs(hw);
    float v = p.y - c;
    float turn = 1.0 - a / (res.y * 0.05);
    float e1 = abs(v - hw);
    float e2 = abs(v + hw);
    float core = exp(-(e1 * e1) / (0.8 * px * px)) + exp(-(e2 * e2) / (0.8 * px * px));
    float halo = exp(-e1 / (6.0 * px)) + exp(-e2 / (6.0 * px));
    float inside = 1.0 - smoothstep(a - 1.5 * px, a + 1.5 * px, abs(v));
    float r = clamp(v / max(a, px), -1.0, 1.0);
    // Silk: brighter where the sheet turns edge-on, with strands running along it like the XMB's
    float fill = inside * (0.1 + 0.3 * turn * turn) * (0.8 - 0.2 * r);
    float fibre = 0.0;
    for (int f = 1; f < 5; f++) {
        float fd = abs(abs(v) - a * float(f) * 0.2);
        fibre += exp(-(fd * fd) / (0.5 * px * px));
    }
    fibre *= inside * 0.1;
    float light = core * (0.55 + 0.3 * turn) + halo * 0.09 + fill + fibre;
    float under = inside * 0.08 * smoothstep(-0.2, 1.0, r) * (1.0 - turn);
    return float2(light, under);
}

float hash(float n) { return fract(sin(n) * 43758.5453); }

// Specks of light drifting along the wave, twinkling
float sparkles(float2 p) {
    float s = 0.0;
    for (int k = 0; k < 26; k++) {
        float fk = float(k);
        float laps = 1.0 + floor(hash(fk * 3.1 + 7.0) * 2.0);
        float x = fract(hash(fk * 1.7 + 1.0) - laps * theta / TAU - shift * 0.8 / res.x) * (res.x + 40.0 * px) - 20.0 * px;
        float y = center(x + shift, 0.0) + (hash(fk * 5.3 + 3.0) - 0.5) * res.y * 0.17
            + 6.0 * px * sin(laps * theta + fk);
        float tw = 0.35 + 0.65 * (0.5 + 0.5 * sin(theta * (2.0 + floor(hash(fk * 9.1) * 3.0)) + fk * 1.7));
        float rad = (0.9 + 0.8 * hash(fk * 2.9 + 5.0)) * px;
        float d = length(p - float2(x, y));
        s += tw * (exp(-(d * d) / (rad * rad)) + 0.12 * exp(-d / (5.0 * px)));
    }
    return s;
}

half4 main(float2 p) {
    float2 uv = p / res;
    half3 col = mix(top.rgb, bottom.rgb, half(smoothstep(0.0, 1.0, uv.y)));
    // A light haze along the wave, the corners a shade deeper
    float hz = (uv.y - 0.6) / 0.2;
    float haze = exp(-hz * hz);
    col = mix(col, glow.rgb, half(0.22 * haze));
    float vig = smoothstep(0.45, 1.15, length((uv - float2(0.5, 0.58)) * float2(1.1, 0.85)));
    col = mix(col, shade.rgb, half(0.18 * vig));
    float2 a = sheet(p, 0.0);
    float2 b = sheet(p, 1.0);
    col = mix(col, shade.rgb, half(clamp(a.y + b.y, 0.0, 0.5)));
    float light = a.x + b.x + sparkles(p) * 0.85;
    col = mix(col, glow.rgb, half(clamp(light, 0.0, 1.0)));
    return half4(col, 1.0);
}
"""

// ── Before Android 13: lines and bokeh ─────────────────────────────────────────────────────────────

private class Bokeh(val x: Float, val y: Float, val r: Float, val alpha: Float)

// Centres and radii as fractions of width / height / width (from the design file's 393 × 852 art)
private val BOKEH = listOf(
    Bokeh(0.13f, 0.27f, 0.28f, 0.35f), Bokeh(0.87f, 0.14f, 0.2f, 0.45f),
    Bokeh(0.86f, 0.81f, 0.33f, 0.3f), Bokeh(0.17f, 0.79f, 0.09f, 0.5f),
)
private const val LINES = 9
private const val TAU = 6.2831855f

@Composable
private fun LineWave(colors: () -> GradientPair, scroll: () -> Float, drift: () -> Float, modifier: Modifier) {
    val rim = vita.rim
    val ink = vita.ink
    Canvas(modifier) {
        val t = drift()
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
