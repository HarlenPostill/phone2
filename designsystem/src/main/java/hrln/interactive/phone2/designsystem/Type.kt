package hrln.interactive.phone2.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Geist and Geist Mono (OFL), bundled as variable fonts in res/font. */
val Geist = FontFamily(listOf(400, 500, 600, 700).map { variable(R.font.geist, it) })
val GeistMono = FontFamily(listOf(400, 500, 600, 700).map { variable(R.font.geist_mono, it) })

private fun geist(size: Float, weight: Int, tracking: Float = 0f) =
    TextStyle(fontFamily = Geist, fontSize = size.sp, fontWeight = FontWeight(weight), letterSpacing = tracking.sp)

/** The Vita scale from the Foundations board (TYPE · GEIST / GEIST MONO), plus the sizes components use. */
@Immutable
data class VitaType(
    val title: TextStyle = geist(28f, 600, -0.6f),
    val heading: TextStyle = geist(20f, 600, -0.4f),
    val label: TextStyle = geist(13.5f, 600),
    val body: TextStyle = geist(12.5f, 400),
    val caption: TextStyle = TextStyle(
        fontFamily = GeistMono, fontSize = 10.5.sp, fontWeight = FontWeight(600), letterSpacing = 0.1.em,
    ),
    val emptyTitle: TextStyle = geist(22f, 600, -0.4f),
    /** The "phone2" wordmark on the onboarding welcome. */
    val wordmark: TextStyle = geist(60f, 600, -2f),
    val query: TextStyle = geist(17f, 500),
    val hit: TextStyle = geist(17f, 600),
    val item: TextStyle = geist(14f, 400),
    val hint: TextStyle = geist(11f, 500),
    val time: TextStyle = geist(11f, 400),
    val badge: TextStyle = geist(12f, 700),
    val count: TextStyle = geist(11f, 700),
    val tag: TextStyle = TextStyle(fontFamily = Geist, fontSize = 10.sp, fontWeight = FontWeight(700), letterSpacing = 0.6.sp),
)

// Mirrors the `typography/*` text styles in design/phone2.fig.
@Immutable
data class Phone2Typography(
    val clock: TextStyle = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Light, lineHeight = 72.sp),
    val title: TextStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    val body: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    val label: TextStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    val vita: VitaType = VitaType(),
)

val LocalPhone2Typography = staticCompositionLocalOf { Phone2Typography() }
