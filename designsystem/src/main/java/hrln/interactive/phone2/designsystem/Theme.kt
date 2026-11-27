package hrln.interactive.phone2.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

@Composable
fun Phone2Theme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalPhone2Colors provides if (dark) DarkColors else LightColors,
        LocalPhone2Typography provides Phone2Typography(),
        content = content,
    )
}

object Phone2 {
    val colors: Phone2Colors
        @Composable @ReadOnlyComposable get() = LocalPhone2Colors.current
    val type: Phone2Typography
        @Composable @ReadOnlyComposable get() = LocalPhone2Typography.current
}
