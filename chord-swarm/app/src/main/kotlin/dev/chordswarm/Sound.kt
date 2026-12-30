package dev.chordswarm

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dev.chordswarm.core.Button
import dev.chordswarm.core.Chord
import dev.chordswarm.core.Settings
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Every button has its own note on a five-note scale, so a chord on the Twiddler plays as a chord, and a word has a tune
 * you start to recognise. All sounds are computed on first run; there are no audio files in the app.
 */
class Sound(context: Context, private val settings: () -> Settings) {
    private val pool = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val vibrator: Vibrator? = if (android.os.Build.VERSION.SDK_INT >= 31) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    }

    @Volatile private var ids: Map<String, Int> = emptyMap()

    init {
        val dir = File(context.cacheDir, "sound-1")
        thread(name = "sounds") {
            dir.mkdirs()
            ids = recipes().mapValues { (name, samples) ->
                val file = File(dir, "$name.wav")
                if (!file.exists()) {
                    // Written under another name first, so a half-written file is never loaded.
                    val part = File(dir, "$name.part")
                    part.writeBytes(wav(samples.value))
                    part.renameTo(file)
                }
                pool.load(file.path, 1)
            }
        }
    }

    fun chord(chord: Chord, level: Float = 0.5f) = chord.buttons.forEach { play(it.code, level / (0.7f + 0.3f * chord.size)) }

    fun play(name: String, level: Float = 0.5f) {
        if (settings().sound) ids[name]?.let { pool.play(it, level, level, 1, 0, 1f) }
    }

    fun buzz(ms: Long, strength: Int) {
        if (settings().haptics) vibrator?.vibrate(VibrationEffect.createOneShot(ms, strength))
    }

    fun release() = pool.release()

    private fun recipes(): Map<String, Lazy<FloatArray>> = buildMap {
        // Pinky lowest, index highest; within a finger the note rises from curl to reach.
        val scale = intArrayOf(0, 2, 4, 7, 9)
        for (b in Button.entries) {
            val step = b.column?.let { (4 - b.finger.ordinal) * 3 + it.ordinal } ?: (12 + b.ordinal)
            put(b.code, lazy { pluck(note(scale[step % 5] + 12 * (step / 5))) })
        }
        put("miss", lazy { tone(0.22) { t -> (sin(2 * PI * 98 * t) + 0.6 * sin(2 * PI * 104 * t)) * exp(-t * 14) * 0.6 } })
        put("kill", lazy { val r = Random(1); tone(0.3) { t -> (sin(2 * PI * (520 + 900 * t) * t) * 0.4 + (r.nextDouble() - 0.5) * 0.5 * exp(-t * 30)) * exp(-t * 11) } })
        put("burn", lazy { val r = Random(2); var low = 0.0; tone(0.6) { t -> low += 0.12 * (r.nextDouble() * 2 - 1 - low); (low * 2.0 + sin(2 * PI * (150 - 110 * t) * t) * 0.5) * exp(-t * 6) } })
        put("free", lazy { arpeggio(listOf(7, 12), 0.06) })
        put("combo", lazy { arpeggio(listOf(12, 16, 19), 0.05) })
        put("wave", lazy { arpeggio(listOf(0, 7), 0.14) })
        put("boss", lazy { arpeggio(listOf(-12, -9, -6), 0.18) })
        put("won", lazy { arpeggio(listOf(0, 4, 7, 12, 16, 19, 24), 0.09) })
        put("lost", lazy { arpeggio(listOf(7, 3, 0, -5), 0.2) })
    }

    private fun note(semitones: Int) = 261.63 * 2.0.pow(semitones / 12.0)

    private inline fun tone(seconds: Double, wave: (Double) -> Double) = FloatArray((seconds * RATE).toInt()) { i ->
        val t = i.toDouble() / RATE
        // Short fades at both ends keep the speaker from clicking.
        (wave(t) * min(1.0, t * 400) * min(1.0, (seconds - t) * 60)).toFloat()
    }

    private fun pluck(f: Double) = tone(0.42) { t ->
        (sin(2 * PI * f * t) * exp(-t * 9) + 0.35 * sin(2 * PI * 4 * f * t) * exp(-t * 32) + 0.15 * sin(2 * PI * 2 * f * t) * exp(-t * 14)) * 0.6
    }

    private fun arpeggio(notes: List<Int>, gap: Double): FloatArray {
        val parts = notes.map { pluck(note(it)) }
        val step = (gap * RATE).toInt()
        val out = FloatArray(step * (notes.size - 1) + parts[0].size)
        parts.forEachIndexed { n, p -> for (i in p.indices) out[n * step + i] += p[i] * 0.8f }
        return out
    }

    private fun wav(samples: FloatArray): ByteArray {
        val b = ByteBuffer.allocate(44 + samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + samples.size * 2).put("WAVEfmt ".toByteArray()).putInt(16)
        b.putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        b.put("data".toByteArray()).putInt(samples.size * 2)
        for (s in samples) b.putShort((s.coerceIn(-1f, 1f) * 32000).toInt().toShort())
        return b.array()
    }

    private companion object { const val RATE = 32000 }
}
