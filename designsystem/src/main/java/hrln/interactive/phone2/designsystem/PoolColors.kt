package hrln.interactive.phone2.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Mirrors the `pool/…` group in design/tokens/Color/{Light,Dark}.tokens.json and the matching
// Color variables in phone2.fig: the pool table Home turns into (design/specs/pool.md).

@Immutable
data class PoolColors(
    val felt: GradientPair,
    val cushion: GradientPair,
    val cushionEdge: Color,
    val wood: GradientPair,
    val woodGrain: Color,
    val woodEdge: Color,
    val pocket: Color,
    val leather: Color,
    val diamond: GradientPair,
    val sight: Color,
    val cue: GradientPair,
    val chalk: Color,
    val ferrule: Color,
    val ebony: Color,
    val wrap: Color,
    val metal: GradientPair,
    val brass: GradientPair,
    val groove: Color,
    val shadow: Color,
    val guide: Color,
    val cueBall: GradientPair,
    val power: GradientPair,
)

val Pool = PoolColors(
    felt = GradientPair(Color(0xFF2A8F50), Color(0xFF0F4F2B)),
    cushion = GradientPair(Color(0xFF2B8A4E), Color(0xFF0B3F22)),
    cushionEdge = Color(0xFF6FD596),
    wood = GradientPair(Color(0xFF8A4422), Color(0xFF4A1F0D)),
    woodGrain = Color(0xFF2E1206),
    woodEdge = Color(0xFFD9965E),
    pocket = Color(0xFF020604),
    leather = Color(0xFF1A0F0A),
    diamond = GradientPair(Color(0xFFFFFFFF), Color(0xFFC9D6E3)),
    sight = Color(0xFFF3E7D3),
    cue = GradientPair(Color(0xFFF4E2BC), Color(0xFFC9A36A)),
    chalk = Color(0xFF3F7FE8),
    ferrule = Color(0xFFF7F3EA),
    ebony = Color(0xFF1C110C),
    wrap = Color(0xFF2C2C33),
    metal = GradientPair(Color(0xFFF2F4F7), Color(0xFF7D8590)),
    brass = GradientPair(Color(0xFFFFE29A), Color(0xFF9C6A1E)),
    groove = Color(0xFF0A1A10),
    shadow = Color(0x80000000),
    guide = Color(0xB3FFFFFF),
    cueBall = GradientPair(Color(0xFFFFFFFF), Color(0xFFE4E9F2)),
    power = GradientPair(Color(0xFFFFE066), Color(0xFFFF4D4D)),
)
