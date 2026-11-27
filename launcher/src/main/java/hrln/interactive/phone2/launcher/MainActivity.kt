package hrln.interactive.phone2.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import hrln.interactive.phone2.designsystem.Phone2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Phone2Theme {
                HomeScreen(apps = AppRepository(this).launchableApps())
            }
        }
    }

    // Pressing Home while already home does nothing for now; a launcher must not finish here.
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = Unit
}
