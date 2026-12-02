package hrln.interactive.phone2.launcher

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// The pool table's physics (design/specs/pool.md › Physics). Plain Kotlin in px, no Android, so it
// can be tested on the JVM. Every tuning number is in dp and scaled by the screen's density.

/** What made a sound, for [PoolSim.step]'s listener. */
enum class PoolSound { Clack, Cushion, Pocket, Cue }

/** One ball: position, velocity and rolling velocity (its spin, as its surface's speed), in px. */
class PoolBall(val id: Int, val startX: Float, val startY: Float) {
    var x = startX
    var y = startY
    var vx = 0f
    var vy = 0f
    var wx = 0f
    var wy = 0f
    var potted = false

    /** Where it dropped: the centre of its pocket, and where the ball was when it went in. */
    var pocketX = 0f
    var pocketY = 0f
    var dropX = 0f
    var dropY = 0f

    /** 0 → 1 as a potted ball sinks into its pocket. */
    var fall = 0f

    val speed: Float get() = hypot(vx, vy)

    fun reset(atX: Float = startX, atY: Float = startY) {
        x = atX; y = atY; vx = 0f; vy = 0f; wx = 0f; wy = 0f
        potted = false; fall = 0f
    }
}

/** A pocket: its centre and radius, px. */
data class PoolPocket(val x: Float, val y: Float, val r: Float)

/**
 * The play area (where ball centres can be is this inset by the ball radius) and its six pockets.
 * Each pocket's mouth is a gap in the cushions, like a real table's jaws.
 */
class PoolTableGeometry(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val ballR: Float,
    cornerR: Float,
    sideR: Float,
    /** How far the pockets sit back into the rails from the play area's edge. */
    pocketBack: Float = 0f,
) {
    val midY = (top + bottom) / 2
    private val c = pocketBack * 0.7f
    val pockets = listOf(
        PoolPocket(left - c, top - c, cornerR),
        PoolPocket(right + c, top - c, cornerR),
        PoolPocket(left - pocketBack, midY, sideR),
        PoolPocket(right + pocketBack, midY, sideR),
        PoolPocket(left - c, bottom + c, cornerR),
        PoolPocket(right + c, bottom + c, cornerR),
    )
    /** How far each cushion stops short of a pocket: 3 ball radii from a corner, 2.1 from a side pocket's centre. */
    val cornerGap = ballR * 3f
    val sideGap = ballR * 2.1f

    /** The cue ball's spot: centred, a quarter of the way up from the bottom cushion. */
    val headX = (left + right) / 2
    val headY = bottom - (bottom - top) / 4

    /** Whether a ball at [y] is in a pocket's mouth on the left or right cushion. */
    fun inSideGap(y: Float) = y < top + cornerGap || y > bottom - cornerGap || abs(y - midY) < sideGap

    /** Whether a ball at [x] is in a pocket's mouth on the top or bottom cushion. */
    fun inEndGap(x: Float) = x < left + cornerGap || x > right - cornerGap
}

/** Tuning, in dp and seconds (design/specs/pool.md › Physics). */
object PoolTuning {
    const val SUBSTEPS = 8
    const val SLIDE = 3600f // dp/s², cloth friction on a sliding ball
    const val ROLL = 320f // dp/s², rolling resistance
    const val DRAG = 0.22f // per second
    const val STOP = 3f // dp/s
    const val BALL_RESTITUTION = 0.94f
    const val CUSHION_RESTITUTION = 0.72f
    const val CUSHION_SPIN = 0.3f
    const val MAX_SHOT = 2600f // dp/s
    const val SILENT = 8f // dp/s: slower hits make no sound
    const val FALL_S = 0.3f // a potted ball sinking, seconds
}

/** The aim guide's answer: where the cue ball would be when it first touches something. */
data class PoolAim(
    val contactX: Float,
    val contactY: Float,
    /** The ball it would hit (null: a cushion), and the direction that ball would go. */
    val target: PoolBall?,
    val targetDirX: Float = 0f,
    val targetDirY: Float = 0f,
)

/** The table in play. [balls] has the cue ball first. [dp] is px per dp. */
class PoolSim(val table: PoolTableGeometry, val balls: List<PoolBall>, private val dp: Float) {
    val cue: PoolBall get() = balls[0]

    /** True while anything moves or sinks. */
    var moving = false
        private set

    private val r get() = table.ballR

    /** Strikes the cue ball along (dirX, dirY) at [power] 0…1: speed, no spin, so it slides. */
    fun shoot(dirX: Float, dirY: Float, power: Float, onSound: (PoolSound, Float, Float) -> Unit) {
        val len = hypot(dirX, dirY).takeIf { it > 0f } ?: return
        val v = PoolTuning.MAX_SHOT * dp * power.coerceIn(0f, 1f)
        cue.vx = dirX / len * v
        cue.vy = dirY / len * v
        cue.wx = 0f
        cue.wy = 0f
        moving = true
        onSound(PoolSound.Cue, power, cue.x)
    }

    /**
     * Advances [dt] seconds. [onSound] gets (sound, strength 0…1, x px) for each hit loud enough to
     * hear. Returns the balls that dropped this step.
     */
    fun step(dt: Float, onSound: (PoolSound, Float, Float) -> Unit): List<PoolBall> {
        val dropped = mutableListOf<PoolBall>()
        val h = dt / PoolTuning.SUBSTEPS
        repeat(PoolTuning.SUBSTEPS) { substep(h, onSound, dropped) }
        // Potted balls sink, then everything is still: a scratched cue ball comes back
        var anything = false
        for (b in balls) {
            if (b.potted && b.fall < 1f) {
                b.fall = min(1f, b.fall + dt / PoolTuning.FALL_S)
                anything = true
            } else if (!b.potted && (b.vx != 0f || b.vy != 0f || b.wx != 0f || b.wy != 0f)) {
                anything = true
            }
        }
        if (!anything && cue.potted) respawnCue()
        moving = anything
        return dropped
    }

    private fun respawnCue() {
        var y = table.headY
        while (y > table.top + r && balls.any { it !== cue && !it.potted && hypot(it.x - table.headX, it.y - y) < r * 2.05f }) y -= r
        cue.reset(table.headX, y)
    }

    private fun substep(h: Float, onSound: (PoolSound, Float, Float) -> Unit, dropped: MutableList<PoolBall>) {
        val slide = PoolTuning.SLIDE * dp * h
        val roll = PoolTuning.ROLL * dp * h
        val stop = PoolTuning.STOP * dp
        for (b in balls) {
            if (b.potted) continue
            friction(b, slide, roll, h, stop)
            b.x += b.vx * h
            b.y += b.vy * h
        }
        collideBalls(onSound)
        for (b in balls) {
            if (b.potted) continue
            cushions(b, onSound)
            pocket(b, onSound, dropped)
        }
    }

    /**
     * Sliding: friction pulls the velocity and the spin towards each other (the spin 2.5× as fast,
     * a solid ball's 1 / (2/5)) until the ball rolls. Rolling: resistance and drag slow both.
     */
    private fun friction(b: PoolBall, slide: Float, roll: Float, h: Float, stop: Float) {
        val sx = b.vx - b.wx
        val sy = b.vy - b.wy
        val slip = hypot(sx, sy)
        if (slip > stop * 0.5f) {
            val k = min(1f, 3.5f * slide / slip)
            val change = slip * k / 3.5f
            b.vx -= sx / slip * change
            b.vy -= sy / slip * change
            b.wx += sx / slip * change * 2.5f
            b.wy += sy / slip * change * 2.5f
            return
        }
        val speed = hypot(b.vx, b.vy)
        val next = max(0f, speed - roll - PoolTuning.DRAG * speed * h)
        if (next < stop) {
            b.vx = 0f; b.vy = 0f; b.wx = 0f; b.wy = 0f
            return
        }
        val s = next / speed
        b.vx *= s; b.vy *= s
        b.wx = b.vx; b.wy = b.vy
    }

    private fun collideBalls(onSound: (PoolSound, Float, Float) -> Unit) {
        val d = r * 2
        for (i in balls.indices) {
            val a = balls[i]
            if (a.potted) continue
            for (j in i + 1 until balls.size) {
                val b = balls[j]
                if (b.potted) continue
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist2 = dx * dx + dy * dy
                if (dist2 >= d * d || dist2 == 0f) continue
                val dist = sqrt(dist2)
                val nx = dx / dist
                val ny = dy / dist
                // Push apart, then trade the speed along the line of centres (equal masses)
                val push = (d - dist) / 2
                a.x -= nx * push; a.y -= ny * push
                b.x += nx * push; b.y += ny * push
                val closing = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny
                if (closing <= 0f) continue
                val j2 = closing * (1 + PoolTuning.BALL_RESTITUTION) / 2
                a.vx -= nx * j2; a.vy -= ny * j2
                b.vx += nx * j2; b.vy += ny * j2
                sound(PoolSound.Clack, closing, (a.x + b.x) / 2, onSound)
            }
        }
    }

    private fun cushions(b: PoolBall, onSound: (PoolSound, Float, Float) -> Unit) {
        val t = table
        val e = PoolTuning.CUSHION_RESTITUTION
        val spin = PoolTuning.CUSHION_SPIN
        if (!t.inSideGap(b.y)) {
            if (b.x < t.left + r) {
                b.x = t.left + r
                if (b.vx < 0f) { sound(PoolSound.Cushion, -b.vx, b.x, onSound); b.vx = -b.vx * e; b.wx = -b.wx * spin }
            } else if (b.x > t.right - r) {
                b.x = t.right - r
                if (b.vx > 0f) { sound(PoolSound.Cushion, b.vx, b.x, onSound); b.vx = -b.vx * e; b.wx = -b.wx * spin }
            }
        }
        if (!t.inEndGap(b.x)) {
            if (b.y < t.top + r) {
                b.y = t.top + r
                if (b.vy < 0f) { sound(PoolSound.Cushion, -b.vy, b.x, onSound); b.vy = -b.vy * e; b.wy = -b.wy * spin }
            } else if (b.y > t.bottom - r) {
                b.y = t.bottom - r
                if (b.vy > 0f) { sound(PoolSound.Cushion, b.vy, b.x, onSound); b.vy = -b.vy * e; b.wy = -b.wy * spin }
            }
        }
    }

    /** Drops a ball whose centre is in a pocket, or that's half a ball past a cushion in its mouth. */
    private fun pocket(b: PoolBall, onSound: (PoolSound, Float, Float) -> Unit, dropped: MutableList<PoolBall>) {
        val t = table
        val past = r * 0.5f
        val jaw = b.x < t.left - past || b.x > t.right + past || b.y < t.top - past || b.y > t.bottom + past
        val p = t.pockets.firstOrNull { hypot(b.x - it.x, b.y - it.y) < it.r } ?: if (jaw) t.pockets.minBy { hypot(b.x - it.x, b.y - it.y) } else return
        sound(PoolSound.Pocket, max(b.speed, PoolTuning.SILENT * dp * 4), b.x, onSound)
        b.potted = true
        b.fall = 0f
        b.dropX = b.x; b.dropY = b.y
        b.pocketX = p.x; b.pocketY = p.y
        b.vx = 0f; b.vy = 0f; b.wx = 0f; b.wy = 0f
        dropped += b
    }

    private fun sound(s: PoolSound, speed: Float, x: Float, onSound: (PoolSound, Float, Float) -> Unit) {
        if (speed < PoolTuning.SILENT * dp) return
        onSound(s, (speed / (PoolTuning.MAX_SHOT * dp)).coerceIn(0f, 1f), x)
    }

    /** What the cue ball would hit first going along (dirX, dirY) (unit length), for the guide. */
    fun aim(dirX: Float, dirY: Float): PoolAim {
        val c = cue
        var best = Float.MAX_VALUE
        var target: PoolBall? = null
        val d = r * 2
        for (b in balls) {
            if (b === c || b.potted) continue
            // Ray from the cue ball against a circle of radius 2r round the other ball
            val ox = b.x - c.x
            val oy = b.y - c.y
            val along = ox * dirX + oy * dirY
            if (along <= 0f) continue
            val perp2 = ox * ox + oy * oy - along * along
            if (perp2 > d * d) continue
            val s = along - sqrt(d * d - perp2)
            if (s in 0f..best) { best = s; target = b }
        }
        // Or the cushion it reaches first
        val t = table
        val wall = minOf(
            if (dirX < 0f) (t.left + r - c.x) / dirX else if (dirX > 0f) (t.right - r - c.x) / dirX else Float.MAX_VALUE,
            if (dirY < 0f) (t.top + r - c.y) / dirY else if (dirY > 0f) (t.bottom - r - c.y) / dirY else Float.MAX_VALUE,
        )
        if (target == null || wall < best) return PoolAim(c.x + dirX * wall, c.y + dirY * wall, null)
        val cx = c.x + dirX * best
        val cy = c.y + dirY * best
        val nx = target.x - cx
        val ny = target.y - cy
        val n = hypot(nx, ny)
        return PoolAim(cx, cy, target, nx / n, ny / n)
    }

    /** Puts every ball back where it started. */
    fun rack() {
        balls.forEach { it.reset() }
        moving = false
    }
}
