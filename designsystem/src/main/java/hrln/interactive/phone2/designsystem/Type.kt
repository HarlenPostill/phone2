package hrln.interactive.phone2.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Mirrors the `typography/*` text styles in design/phone2.fig.
@Immutable
data class Phone2Typography(
    val clock: TextStyle = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Light, lineHeight = 72.sp),
    val title: TextStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    val body: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    val label: TextStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
)

val LocalPhone2Typography = staticCompositionLocalOf { Phone2Typography() }
