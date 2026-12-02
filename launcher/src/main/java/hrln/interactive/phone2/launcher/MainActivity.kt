package hrln.interactive.phone2.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.LocalHapticLevel
import hrln.interactive.phone2.designsystem.LocalTilt
import hrln.interactive.phone2.designsystem.rememberTilt
import hrln.interactive.phone2.designsystem.Phone2Theme

class MainActivity : ComponentActivity() {
    private lateinit var state: HomeState

    override fun onCreate(savedInstanceState: Bundle?) {
        // Edge to edge over the real status bar, with dark icons on the light wallpaper
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val settings = LauncherSettings.get(this)
        state = HomeState(AppRepository(this), SampleNotifications(), settings)
        // A launcher never finishes on Back; search and selection add their own handlers on top
        onBackPressedDispatcher.addCallback(this) {}
        setContent {
            // The Vita home is light only
            Phone2Theme(dark = false) {
                CompositionLocalProvider(LocalHapticLevel provides settings.haptics, LocalTilt provides rememberTilt(settings.tiltShine)) {
                    // Onboarding sits over Home until it's done (design/specs/onboarding.md); then it
                    // falls away and the first arrival plays underneath
                    val onboarding = !settings.onboardingDone
                    SideEffect { state.onboardingOpen = onboarding }
                    // While onboarding fully covers Home, Home isn't composed: drawing its wallpaper,
                    // bubbles and tilt underneath made every tap in onboarding lag. It comes back on
                    // the last step, so its apps are loaded and the arrival is ready before the reveal.
                    var covered by remember { mutableStateOf(onboarding) }
                    var lastStep by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxSize()) {
                        if (!covered || lastStep) HomeScreen(state)
                        val motion = Phone2.motion
                        AnimatedVisibility(
                            visible = onboarding,
                            enter = fadeIn(motion.tween(motion.duration.medium)),
                            exit = slideOutVertically(motion.spring.firm.spec()) { it } + fadeOut(motion.tween(motion.duration.medium)),
                        ) {
                            val shown = transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible
                            SideEffect { covered = shown }
                            OnboardingScreen(settings, onLastStep = { lastStep = it }) { settings.onboardingDone = true }
                        }
                        // Gone: nothing covers Home
                        if (!onboarding) SideEffect { covered = false }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Updater.onHomeResumed(this, lifecycleScope)
    }

    override fun onPause() {
        Updater.onHomePaused()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        Updater.onHomeStopped(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) state.homePresses.tryEmit(Unit)
    }
}
