package hrln.interactive.phone2.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Mirrors the `vita/…` group in design/tokens/Color/{Light,Dark}.tokens.json and the matching
// Color variables in phone2.fig. Kept in its own file so it's initialised before Color.kt uses it.

/** A two-stop vertical gradient token (`vita/<name>/start` → `vita/<name>/end`). */
@Immutable
data class GradientPair(val start: Color, val end: Color) {
    val brush: Brush get() = Brush.verticalGradient(listOf(start, end))
}

/** Depth colours from the bubble and glass recipes (`vita/shadow/…`). */
@Immutable
data class VitaShadows(val bubble: Color, val glass: Color, val badge: Color, val focus: Color)

/** Inner light and dark used inside spheres (`vita/light/…`). */
@Immutable
data class VitaLights(val bounce: Color, val shine: Color, val core: Color)

// The Vita home palette (`vita/*` in the token JSON and the fig). Light only by design: the Dark
// token file carries the same values.
@Immutable
data class VitaColors(
    val ink: Color,
    val mute: Color,
    val accent: Color,
    val sheet: Color,
    val sheetText: Color,
    val sheetMute: Color,
    val rim: Color,
    val veil: Color,
    val track: Color,
    val wave: Color,
    val listenAccent: Color,
    val topHitText: Color,
    val topHitAction: Color,
    val askText: Color,
    val askMute: Color,
    val shadow: VitaShadows,
    val light: VitaLights,
    val gloss: GradientPair,
    val wallpaper: GradientPair,
    val wallpaperListen: GradientPair,
    val wallpaperUnread: GradientPair,
    val wallpaperTalk: GradientPair,
    val wallpaperGo: GradientPair,
    val wallpaperWork: GradientPair,
    val wallpaperPlay: GradientPair,
    val card: GradientPair,
    val badge: GradientPair,
    val orb: GradientPair,
    val topHit: GradientPair,
    val glass: GradientPair,
    val pillOn: GradientPair,
    val pillOff: GradientPair,
    val routeOn: GradientPair,
    val success: GradientPair,
    val ask: GradientPair,
    val nowPlaying: GradientPair,
    val play: GradientPair,
)

val Vita = VitaColors(
    ink = Color(0xFF0F1B3D),
    mute = Color(0xFF7A86A6),
    accent = Color(0xFF2563FF),
    sheet = Color(0xFF05070D),
    sheetText = Color(0xFF9AA3BD),
    sheetMute = Color(0xFF5D6680),
    rim = Color(0xFFFFFFFF),
    veil = Color(0xF5F1F5FF),
    track = Color(0xFFE8EEFF),
    wave = Color(0xFF9DB8FF),
    listenAccent = Color(0xFFB8264F),
    topHitText = Color(0xFF14A44D),
    topHitAction = Color(0xFF0C8A45),
    askText = Color(0xFF2A1F66),
    askMute = Color(0xFF7A6FB8),
    shadow = VitaShadows(
        bubble = Color(0x400F1B3D),
        glass = Color(0x261D3F9E),
        badge = Color(0x661F4FE0),
        focus = Color(0x992563FF),
    ),
    light = VitaLights(bounce = Color(0x66FFFFFF), shine = Color(0x8CFFFFFF), core = Color(0x30000000)),
    gloss = GradientPair(Color(0xB3FFFFFF), Color(0x00FFFFFF)),
    wallpaper = GradientPair(Color(0xFFF4F8FF), Color(0xFFCFDDFF)),
    wallpaperListen = GradientPair(Color(0xFFFFF4F0), Color(0xFFFFD3E0)),
    wallpaperUnread = GradientPair(Color(0xFFF4F3FF), Color(0xFFD9D5FF)),
    wallpaperTalk = GradientPair(Color(0xFFF0FAFF), Color(0xFFC6E8FA)),
    wallpaperGo = GradientPair(Color(0xFFF1FCF5), Color(0xFFC9EED8)),
    wallpaperWork = GradientPair(Color(0xFFFFF9EE), Color(0xFFFBE2BE)),
    wallpaperPlay = GradientPair(Color(0xFFF9F2FF), Color(0xFFE4D0FF)),
    card = GradientPair(Color(0xFFF4F8FF), Color(0xFFD9E5FF)),
    badge = GradientPair(Color(0xFF5C95FF), Color(0xFF1F4FE0)),
    orb = GradientPair(Color(0xFF8FB5FF), Color(0xFF4B3DF5)),
    topHit = GradientPair(Color(0xFFF1FFF6), Color(0xFFD6F6E3)),
    glass = GradientPair(Color(0xF2FFFFFF), Color(0xE6F0F5FF)),
    pillOn = GradientPair(Color(0xFFFFFFFF), Color(0xFFEAF0FF)),
    pillOff = GradientPair(Color(0xA6FFFFFF), Color(0x59FFFFFF)),
    routeOn = GradientPair(Color(0xFF6FA0FF), Color(0xFF1E4FF0)),
    success = GradientPair(Color(0xFF5BE584), Color(0xFF1DAA52)),
    ask = GradientPair(Color(0xFFF3EFFF), Color(0xFFE1D9FF)),
    nowPlaying = GradientPair(Color(0xE6FFFFFF), Color(0xD9FFF1F5)),
    play = GradientPair(Color(0xFFFF7A9C), Color(0xFFD9365B)),
)

