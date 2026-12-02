package hrln.interactive.phone2.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Mirrors design/tokens/Color/{Light,Dark}.tokens.json. Names match the OpenPencil variables
// one-to-one (`background`, `textPrimary`, `accent`...). Change the JSON and this file together.
@Immutable
data class Phone2Colors(
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val divider: Color,
    val vita: VitaColors = Vita,
    val pool: PoolColors = Pool,
)

val LightColors = Phone2Colors(
    background = Color(0xFFF7F7F5),
    surface = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF6B6B6B),
    accent = Color(0xFF3D5AFE),
    divider = Color(0xFFE4E4E0),
)

val DarkColors = Phone2Colors(
    background = Color(0xFF000000),
    surface = Color(0xFF141414),
    textPrimary = Color(0xFFF2F2F2),
    textSecondary = Color(0xFF9A9A9A),
    accent = Color(0xFF8C9EFF),
    divider = Color(0xFF262626),
)

val LocalPhone2Colors = staticCompositionLocalOf { LightColors }
