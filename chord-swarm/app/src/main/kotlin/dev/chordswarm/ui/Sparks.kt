package dev.chordswarm.ui

import androidx.compose.ui.graphics.Color
import dev.chordswarm.core.Chord
import dev.chordswarm.core.Enemy
import dev.chordswarm.core.Finger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Short-lived effects over the field. Positions use the field's own 0 to 1 coordinates. */
class Sparks {
    class Zap(val x: Float, val y: Float, val color: Color, var left: Float = 180f)
    class Dust(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Color, val size: Float, val life: Float, var left: Float = life)
    class Note(val text: String, val x: Float, var y: Float, val color: Color, val big: Boolean, var left: Float = 900f)

    val zaps = mutableListOf<Zap>()
    val dust = mutableListOf<Dust>()
    val notes = mutableListOf<Note>()
    var shakeX = 0f
        private set
    private var shaking = 0f
    /** Rises when a bug reaches the lamp, then fades. */
    var flash = 0f
        private set
    var beamX = 0.5f
        private set
    var beamY = 0.5f
        private set
    var time = 0f
        private set

    fun clear() {
        zaps.clear(); dust.clear(); notes.clear()
        shaking = 0f; flash = 0f; shakeX = 0f
    }

    fun aim(x: Float, y: Float) { beamX += (x - beamX) * 0.14f; beamY += (y - beamY) * 0.14f }

    fun update(dt: Float) {
        time += dt
        zaps.removeAll { it.left -= dt; it.left <= 0 }
        notes.removeAll { it.left -= dt; it.y -= dt * 0.00006f; it.left <= 0 }
        val drag = exp(-dt / 420f)
        dust.removeAll { d ->
            d.left -= dt; d.x += d.vx * dt; d.y += d.vy * dt; d.vx *= drag; d.vy = d.vy * drag + dt * 0.0000006f
            d.left <= 0
        }
        shaking *= exp(-dt / 90f)
        shakeX = sin(time / 14f) * shaking
        flash *= exp(-dt / 220f)
    }

    fun zap(e: Enemy, chord: Chord) {
        zaps += Zap(e.drawX, e.y, chord.color)
        puff(e.drawX, e.y, listOf(chord.color), 5, 0.00022f)
    }

    fun caught(e: Enemy, points: Int, asChord: Boolean) {
        val colors = Finger.entries.drop(1).map { it.color }
        puff(e.drawX, e.y, if (asChord) colors + Night.lamp else colors.shuffled().take(2), if (asChord) 34 else 18, if (asChord) 0.0006f else 0.00042f)
        notes += Note(if (asChord) "chord!\u00A0+$points" else "+$points", e.drawX, e.y, if (asChord) Night.lamp else Night.moonlight, asChord)
    }

    fun combo(multiplier: Int) { notes += Note("×$multiplier", 0.5f, 0.45f, Night.lamp, true, 1100f) }

    fun burn(e: Enemy) {
        flash = 1f
        puff(e.drawX, 0.98f, listOf(Night.ember, Night.lamp), 26, 0.0005f)
    }

    fun shake(amount: Float) { shaking = maxOf(shaking, amount) }

    private fun puff(x: Float, y: Float, colors: List<Color>, n: Int, speed: Float) = repeat(n) {
        val a = Random.nextFloat() * 2 * PI.toFloat()
        val v = speed * (0.25f + Random.nextFloat())
        dust += Dust(x, y, cos(a) * v, sin(a) * v * 0.7f, colors.random(), 1.4f + Random.nextFloat() * 2.4f, 380f + Random.nextFloat() * 420f)
    }
}
