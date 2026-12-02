package hrln.interactive.phone2.launcher

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * The pool table's sounds (design/specs/pool.md › Sounds), synthesised once into WAVs in the cache
 * and played through a [SoundPool]: no asset files. [load] runs off the main thread; until it
 * finishes, [play] is silent.
 */
class PoolSounds(private val context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    @Volatile private var ids: Map<PoolSound, IntArray> = emptyMap()
    private val jitter = Random(7)

    /** Synthesises the sounds and loads them. Call from a background thread. */
    fun load() {
        val dir = File(context.cacheDir, "pool-sounds-v$VERSION").apply { mkdirs() }
        fun file(name: String, samples: () -> FloatArray): Int {
            val f = File(dir, "$name.wav")
            if (!f.exists()) writeWav(f, samples())
            return pool.load(f.path, 1)
        }
        ids = mapOf(
            PoolSound.Clack to IntArray(3) { v -> file("clack$v") { Synth.clack(v) } },
            PoolSound.Cushion to intArrayOf(file("cushion") { Synth.cushion() }),
            PoolSound.Pocket to intArrayOf(file("pocket") { Synth.pocket() }),
            PoolSound.Cue to intArrayOf(file("cue") { Synth.cue() }),
        )
    }

    /** Plays [sound] at [strength] 0…1, panned by [pan] −1 (left) … 1 (right). */
    fun play(sound: PoolSound, strength: Float, pan: Float) {
        val variants = ids[sound] ?: return
        val id = variants[jitter.nextInt(variants.size)]
        // Loudness grows quickly with speed, then levels off; quiet hits still read
        val volume = (0.12f + 0.88f * Math.pow(strength.toDouble(), 0.6).toFloat()).coerceIn(0f, 1f)
        val p = pan.coerceIn(-1f, 1f) * 0.6f
        val rate = 1f + (jitter.nextFloat() - 0.5f) * 0.1f
        pool.play(id, volume * (1f - p.coerceAtLeast(0f)), volume * (1f + p.coerceAtMost(0f)), 1, 0, rate)
    }

    fun release() = pool.release()

    private fun writeWav(f: File, data: FloatArray) {
        val tmp = File(f.path + ".tmp")
        RandomAccessFile(tmp, "rw").use { out ->
            out.setLength(0)
            val bytes = data.size * 2
            fun i32(v: Int) = out.write(byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte()))
            fun i16(v: Int) = out.write(byteArrayOf(v.toByte(), (v shr 8).toByte()))
            out.writeBytes("RIFF"); i32(36 + bytes); out.writeBytes("WAVE")
            out.writeBytes("fmt "); i32(16); i16(1); i16(1); i32(RATE); i32(RATE * 2); i16(2); i16(16)
            out.writeBytes("data"); i32(bytes)
            val buf = ByteArray(bytes)
            data.forEachIndexed { i, s ->
                val v = (s.coerceIn(-1f, 1f) * 32767).toInt()
                buf[i * 2] = v.toByte(); buf[i * 2 + 1] = (v shr 8).toByte()
            }
            out.write(buf)
        }
        tmp.renameTo(f)
    }

    private companion object {
        const val MAX_STREAMS = 8
        const val RATE = 44100
        const val VERSION = 1
    }

    /** Recipes for each sound: damped partials and filtered noise (pool.md › Sounds). */
    private object Synth {
        /** A damped sine partial: frequency, amplitude, decay time (s), all at sample [t]. */
        private fun partial(t: Float, f: Float, a: Float, tau: Float, phase: Float = 0f) =
            a * sin(2 * PI.toFloat() * f * t + phase) * exp(-t / tau)

        private fun buffer(seconds: Float) = FloatArray((seconds * RATE).toInt())

        private fun normalise(b: FloatArray, peak: Float): FloatArray {
            val m = b.maxOf { kotlin.math.abs(it) }.takeIf { it > 0f } ?: return b
            for (i in b.indices) b[i] *= peak / m
            // A 2 ms fade at the end, so nothing clicks off
            val fade = RATE / 500
            for (i in 0 until fade) b[b.size - 1 - i] *= i / fade.toFloat()
            return b
        }

        /** One ball-on-ball click into [b] at [at] seconds, its partials scaled by [shift]. */
        private fun click(b: FloatArray, at: Float, shift: Float, gain: Float, rnd: Random) {
            val start = (at * RATE).toInt()
            for (i in start until b.size) {
                val t = (i - start) / RATE.toFloat()
                if (t > 0.09f) break
                var s = partial(t, 2650f * shift, 1f, 0.018f) +
                    partial(t, 3900f * shift, 0.6f, 0.012f, 0.7f) +
                    partial(t, 5400f * shift, 0.35f, 0.008f, 1.9f) +
                    partial(t, 7800f * shift, 0.15f, 0.004f, 0.3f) +
                    partial(t, 1250f * shift, 0.4f, 0.025f, 2.4f)
                // The hard contact itself: a very short burst of noise
                s += (rnd.nextFloat() * 2 - 1) * 0.9f * exp(-t / 0.0006f)
                b[i] += s * gain
            }
        }

        fun clack(variant: Int): FloatArray {
            val b = buffer(0.1f)
            click(b, 0f, listOf(1f, 0.96f, 1.045f)[variant], 1f, Random(variant))
            return normalise(b, 0.95f)
        }

        /** Low-passed noise (a one-pole filter) under an envelope. */
        private fun thump(b: FloatArray, f: Float, tau: Float, noise: Float, noiseTau: Float, rnd: Random, lowpass: Float = 0.06f) {
            var lp = 0f
            for (i in b.indices) {
                val t = i / RATE.toFloat()
                lp += ((rnd.nextFloat() * 2 - 1) - lp) * lowpass
                b[i] += partial(t, f, 1f, tau) + partial(t, f * 2.6f, 0.25f, tau * 0.4f, 1f) + lp * noise * exp(-t / noiseTau)
            }
        }

        fun cushion(): FloatArray {
            val b = buffer(0.16f)
            thump(b, 160f, 0.05f, 2.2f, 0.03f, Random(11))
            return normalise(b, 0.8f)
        }

        fun pocket(): FloatArray {
            val b = buffer(0.5f)
            val rnd = Random(23)
            thump(b, 95f, 0.14f, 3f, 0.06f, rnd, lowpass = 0.04f)
            // Rattling down the pocket: three clicks closing up and getting quieter
            click(b, 0.055f, 0.7f, 0.35f, rnd)
            click(b, 0.1f, 0.66f, 0.25f, rnd)
            click(b, 0.13f, 0.64f, 0.16f, rnd)
            return normalise(b, 0.9f)
        }

        fun cue(): FloatArray {
            val b = buffer(0.07f)
            val rnd = Random(31)
            for (i in b.indices) {
                val t = i / RATE.toFloat()
                b[i] = partial(t, 900f, 0.8f, 0.012f) + partial(t, 1800f, 0.4f, 0.008f, 1f) +
                    partial(t, 3200f, 0.15f, 0.004f, 2f) + (rnd.nextFloat() * 2 - 1) * 0.5f * exp(-t / 0.001f)
            }
            return normalise(b, 0.85f)
        }
    }
}
