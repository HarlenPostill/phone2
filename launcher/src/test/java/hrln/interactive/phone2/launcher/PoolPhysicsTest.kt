package hrln.interactive.phone2.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PoolPhysicsTest {
    // A 384 × 700 dp play area at density 1, 26 dp balls (the Pixel's 52 dp balls)
    private val table = PoolTableGeometry(0f, 0f, 384f, 700f, ballR = 26f, cornerR = 42f, sideR = 36f)
    private val frame = 1f / 60f

    private fun sim(vararg at: Pair<Float, Float>) = PoolSim(table, at.mapIndexed { i, (x, y) -> PoolBall(i, x, y) }, dp = 1f)

    private fun PoolSim.run(seconds: Float, sounds: MutableList<PoolSound> = mutableListOf()): MutableList<PoolSound> {
        var t = 0f
        while (t < seconds) { step(frame) { s, _, _ -> sounds += s }; t += frame }
        return sounds
    }

    @Test fun `a shot slides, then rolls at five sevenths of its speed`() {
        val s = sim(192f to 600f)
        s.shoot(0f, -1f, 0.5f) { _, _, _ -> }
        val v0 = s.cue.speed
        s.run(0.5f)
        assertEquals(s.cue.vy, s.cue.wy, 0.01f) // rolling: spin matches speed
        assertTrue(s.cue.speed < v0 * 5f / 7f)
    }

    @Test fun `a stunned head-on hit stops the cue ball dead`() {
        val s = sim(192f to 500f, 192f to 440f) // touching distance is 52; this is 60
        s.shoot(0f, -1f, 1f) { _, _, _ -> }
        s.step(frame) { _, _, _ -> }
        // Still sliding when it hits: nearly all its speed goes to the object ball
        assertTrue(s.balls[1].vy < -1500f)
        assertTrue(s.cue.speed < 200f)
    }

    @Test fun `a rolling cue ball follows through after a full hit`() {
        val s = sim(192f to 650f, 192f to 200f)
        s.shoot(0f, -1f, 0.6f) { _, _, _ -> }
        s.run(1.2f)
        // By the time it gets there it rolls; after the hit its topspin carries it forward
        assertTrue(s.balls[1].y < 200f)
        assertTrue("cue ball moved on past the contact point", s.cue.y < 200f + 52f)
    }

    @Test fun `balls bounce off cushions and lose speed`() {
        val s = sim(192f to 200f)
        s.shoot(1f, 0f, 0.4f) { _, _, _ -> }
        val sounds = s.run(0.6f)
        assertTrue(PoolSound.Cushion in sounds)
        assertTrue(s.cue.x <= 384f - 26f)
    }

    @Test fun `everything comes to rest`() {
        val s = sim(192f to 600f, 150f to 300f, 230f to 300f, 192f to 230f)
        s.shoot(0.1f, -1f, 1f) { _, _, _ -> }
        s.run(20f)
        assertFalse(s.moving)
        s.balls.filterNot { it.potted }.forEach { assertEquals(0f, it.speed, 0f) }
    }

    @Test fun `a ball sent into the corner is potted, and a scratched cue ball comes back`() {
        // The object ball sits on the line from the cue ball to the top-left corner
        val s = sim(192f to 600f, 96f to 300f)
        val sounds = mutableListOf<PoolSound>()
        val dropped = mutableListOf<Int>()
        s.shoot(-192f, -600f, 0.9f) { snd, _, _ -> sounds += snd }
        var t = 0f
        while (t < 10f) { dropped += s.step(frame) { snd, _, _ -> sounds += snd }.map { it.id }; t += frame }
        assertTrue(s.balls[1].potted)
        assertTrue(PoolSound.Pocket in sounds)
        assertFalse(s.moving)
        assertFalse("cue ball on the table", s.cue.potted)
    }

    @Test fun `a ball rolling along the side rail drops into the side pocket`() {
        val s = sim(26f to 650f)
        val dropped = mutableListOf<PoolBall>()
        s.shoot(0f, -1f, 0.7f) { _, _, _ -> }
        var t = 0f
        while (t < 3f) { dropped += s.step(frame) { _, _, _ -> }; t += frame }
        assertEquals(listOf(s.cue), dropped)
        // Scratched: back on the head spot once everything stopped
        assertFalse(s.cue.potted)
        assertEquals(table.headY, s.cue.y, 0.01f)
    }

    @Test fun `the aim guide finds the first ball on the line`() {
        val s = sim(192f to 600f, 192f to 300f, 192f to 200f)
        val a = s.aim(0f, -1f)
        assertEquals(s.balls[1], a.target)
        assertEquals(352f, a.contactY, 0.5f)
        assertEquals(-1f, a.targetDirY, 0.01f)
    }
}
