package hrln.interactive.phone2.designsystem

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.exp

/**
 * How the phone is tilted away from the way you're holding it (design/specs/motion.md › Tilt shine),
 * for the spheres' moving reflection. [highlight] points where an overhead light's reflection slides
 * to, in screen directions (x right, y down), each −1…1. It's a state read while drawing, so the
 * spheres redraw as you tilt without recomposing.
 *
 * Motion sensors need no Android permission. The neutral hold drifts after you over a few seconds,
 * so any comfortable angle reads as level and only the tilt you add moves the shine.
 */
@Stable
class Tilt internal constructor() {
    internal val state = mutableStateOf(Offset.Zero)
    val highlight: Offset get() = state.value
}

/** The current [Tilt], or null when Tilt shine is off (spheres draw their still gloss). */
val LocalTilt = staticCompositionLocalOf<Tilt?> { null }

/** Whether this phone has a sensor Tilt shine can use (gravity, or the accelerometer). */
fun hasTiltSensor(context: Context): Boolean = context.getSystemService(SensorManager::class.java)?.let {
    it.getDefaultSensor(Sensor.TYPE_GRAVITY) != null || it.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
} ?: false

/**
 * Listens to gravity (or the accelerometer) while the screen is resumed and [enabled], and returns
 * the [Tilt] to provide as [LocalTilt]; null when off or there's no sensor.
 */
@Composable
fun rememberTilt(enabled: Boolean): Tilt? {
    val context = LocalContext.current
    val tilt = remember { Tilt() }
    val available = remember { hasTiltSensor(context) }
    LifecycleResumeEffect(enabled, available) {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = if (enabled && sensor != null) TiltListener(tilt).also {
            manager.registerListener(it, sensor, SensorManager.SENSOR_DELAY_GAME)
        } else null
        onPauseOrDispose {
            listener?.let { manager?.unregisterListener(it) }
            tilt.state.value = Offset.Zero
        }
    }
    return if (enabled && available) tilt else null
}

private class TiltListener(private val tilt: Tilt) : SensorEventListener {
    private var lastNs = 0L
    // Gravity along the screen's x and y, in g: smoothed (fast) and the neutral hold (slow)
    private var gx = 0f
    private var gy = 0f
    private var nx = 0f
    private var ny = 0f

    override fun onSensorChanged(e: SensorEvent) {
        val x = e.values[0] / SensorManager.GRAVITY_EARTH
        val y = e.values[1] / SensorManager.GRAVITY_EARTH
        if (lastNs == 0L) {
            gx = x; gy = y; nx = x; ny = y; lastNs = e.timestamp
            return
        }
        val dt = ((e.timestamp - lastNs) / 1e9f).coerceIn(0f, 0.25f)
        lastNs = e.timestamp
        // Low-pass: the raw accelerometer shakes with every step; the neutral follows over seconds
        val fast = 1f - exp(-dt / Tuning.SMOOTH_S)
        val slow = 1f - exp(-dt / Tuning.NEUTRAL_S)
        gx += (x - gx) * fast
        gy += (y - gy) * fast
        nx += (gx - nx) * slow
        ny += (gy - ny) * slow
        // Right edge down → the up vector leans left → the reflection slides left (−x). Top edge
        // up → the up vector leans along +y (the screen's top) → the reflection slides up (−y on screen).
        val hx = ((gx - nx) / Tuning.FULL_G).coerceIn(-1f, 1f)
        val hy = (-(gy - ny) / Tuning.FULL_G).coerceIn(-1f, 1f)
        tilt.state.value = Offset(hx, hy)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
}

private object Tuning {
    /** Smoothing on the raw reading, seconds. */
    const val SMOOTH_S = 0.08f

    /** How long the neutral hold takes to catch up with a new angle, seconds. */
    const val NEUTRAL_S = 3.5f

    /** The tilt, in g along the screen (≈ sin 20°), that moves the shine all the way. */
    const val FULL_G = 0.34f
}
