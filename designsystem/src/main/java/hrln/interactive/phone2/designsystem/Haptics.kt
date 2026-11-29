package hrln.interactive.phone2.designsystem

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * The home's haptics (design/specs/motion.md › Haptics). Each one names what happened, not how it
 * feels, and maps to the platform's own feedback so it follows the system haptics setting and the
 * device's tuning. Keep them light: one per moment, never for something the finger didn't cause.
 */
enum class Haptic {
    /** A page or a segment snaps over: category pages, vertical pages, the Auto / Web / Ask switch. */
    Tick,

    /** A drag crosses the point where letting go will do something: pull to search past 88. */
    Threshold,

    /** The drag goes back under that point. */
    ThresholdRelease,

    /** Something gets focus without leaving home: a tap opens an app's orbit. */
    Focus,

    /** A long-press lands: a bubble's system actions. */
    LongPress,

    /** A small action finishes on the spot: Mark all read. */
    Confirm,
}

class Haptics internal constructor(private val view: View) {
    fun perform(h: Haptic) {
        val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        val constant = when (h) {
            Haptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
            Haptic.Threshold -> if (modern) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CONTEXT_CLICK
            Haptic.ThresholdRelease -> if (modern) HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE else HapticFeedbackConstants.CLOCK_TICK
            Haptic.Focus -> HapticFeedbackConstants.CONTEXT_CLICK
            Haptic.LongPress -> HapticFeedbackConstants.LONG_PRESS
            Haptic.Confirm -> HapticFeedbackConstants.CONFIRM
        }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
