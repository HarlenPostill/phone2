package hrln.interactive.phone2.launcher

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import hrln.interactive.phone2.designsystem.GradientPair
import hrln.interactive.phone2.designsystem.Phone2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The system's home-screen wallpaper shows for a moment as you leave an app, before Home draws
 * over it (settings.md › Home wallpaper). Matching it to All's `vita/wallpaper` gradient makes
 * that moment fade straight into Home. Only the home screen's wallpaper changes, never the lock
 * screen's.
 */
object HomeWallpaper {
    /** Sets the home-screen wallpaper to [colors], top to bottom, and remembers its id. */
    suspend fun match(context: Context, settings: LauncherSettings, colors: GradientPair): Boolean = withContext(Dispatchers.Default) {
        runCatching {
            val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            val w = bounds.width()
            val h = bounds.height()
            val bitmap = createBitmap(w, h)
            Canvas(bitmap).drawRect(
                0f, 0f, w.toFloat(), h.toFloat(),
                Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), colors.start.toArgb(), colors.end.toArgb(), Shader.TileMode.CLAMP) },
            )
            val id = WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
            withContext(Dispatchers.Main) { settings.wallpaperId = id }
            id > 0
        }.getOrDefault(false)
    }

    /** Whether the home-screen wallpaper is still the one phone2 set (not changed since). */
    fun isMatched(context: Context, settings: LauncherSettings): Boolean = settings.wallpaperId > 0 && runCatching {
        WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM) == settings.wallpaperId
    }.getOrDefault(false)
}

/** Whether the home wallpaper matches (re-checked on resume), and a way to match it. */
class WallpaperMatch(val matched: Boolean, val busy: Boolean, val match: () -> Unit)

@Composable
fun rememberWallpaperMatch(settings: LauncherSettings): WallpaperMatch {
    val context = LocalContext.current
    val colors = Phone2.vita.wallpaper
    val scope = rememberCoroutineScope()
    var matched by remember { mutableStateOf(HomeWallpaper.isMatched(context, settings)) }
    var busy by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        matched = HomeWallpaper.isMatched(context, settings)
        onPauseOrDispose {}
    }
    return WallpaperMatch(matched, busy) {
        if (busy) return@WallpaperMatch
        busy = true
        scope.launch {
            matched = HomeWallpaper.match(context, settings, colors) || HomeWallpaper.isMatched(context, settings)
            busy = false
        }
    }
}
