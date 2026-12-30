package dev.chordswarm.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.random.Random

/** A moth drawn from a number: the same seed always gives the same wings. Coordinates run from -1 to 1. */
class Moth(seed: Int) {
    // Neighbouring seeds would give neighbouring shapes, so the seed is scrambled and the first few draws are dropped.
    private val r = Random((seed * -0x61c88647) xor (seed ushr 3) * 0x5bd1e995).also { r -> r.nextBytes(32) }
    private fun f(a: Float, b: Float) = a + r.nextFloat() * (b - a)

    private val tip = Offset(f(0.78f, 1f), f(-0.85f, -0.18f))
    private val hook = f(-0.06f, 0.2f)
    private val trail = f(-0.06f, 0.26f)
    private val hind = Offset(f(0.42f, 0.8f), f(0.4f, 0.9f))
    private val tailed = r.nextFloat() < 0.4f
    private val spot = Offset(tip.x * f(0.56f, 0.66f), tip.y * 0.5f + f(-0.02f, 0.08f))
    private val spotSize = f(0.08f, 0.14f)
    private val hindSpot = r.nextFloat() < 0.55f
    private val bands = r.nextInt(0, 3)
    private val feathered = r.nextBoolean()

    private val fore = Path().apply {
        moveTo(0.04f, -0.2f)
        cubicTo(0.3f, tip.y - 0.12f, tip.x * 0.7f, tip.y - 0.2f, tip.x, tip.y)
        cubicTo(tip.x + hook, tip.y + 0.22f, tip.x * 0.86f, trail, tip.x * 0.74f, trail + 0.06f)
        cubicTo(0.45f, trail + 0.12f, 0.2f, 0.12f, 0.05f, 0.1f)
        close()
    }
    private val back = Path().apply {
        moveTo(0.05f, 0.02f)
        cubicTo(0.4f, 0f, hind.x + 0.18f, 0.1f, hind.x, hind.y * 0.7f)
        if (tailed) {
            cubicTo(hind.x * 0.9f, hind.y, hind.x * 0.85f, hind.y + 0.12f, hind.x * 0.8f, hind.y + 0.22f)
            cubicTo(hind.x * 0.66f, hind.y + 0.1f, hind.x * 0.62f, hind.y, hind.x * 0.5f, hind.y * 0.92f)
        } else {
            cubicTo(hind.x * 0.9f, hind.y, hind.x * 0.6f, hind.y + 0.08f, hind.x * 0.4f, hind.y * 0.9f)
        }
        cubicTo(0.18f, 0.6f, 0.06f, 0.4f, 0.04f, 0.3f)
        close()
    }
    private val band = List(bands) { i ->
        val at = 0.42f + 0.26f * i
        Path().apply {
            moveTo(tip.x * at + 0.05f, tip.y * (at + 0.18f))
            cubicTo(tip.x * at + 0.14f, tip.y * at * 0.5f, tip.x * at - 0.02f, 0f, tip.x * at + 0.04f, trail * 0.8f)
        }
    }
    private val antenna = Path().apply {
        moveTo(0.03f, -0.38f)
        cubicTo(0.06f, -0.58f, 0.2f, -0.68f, 0.32f, -0.7f)
    }

    /** [flap] from 0 (wings raised) to 1 (spread). [ghost] draws only an outline, for bugs not caught yet. */
    fun DrawScope.draw(center: Offset, radius: Float, flap: Float, wing: Color, under: Color, mark: Color, alpha: Float = 1f, ghost: Boolean = false) {
        for (side in intArrayOf(1, -1)) withTransform({
            translate(center.x, center.y)
            scale(side * radius * (0.5f + 0.5f * flap), radius, Offset.Zero)
        }) {
            if (ghost) {
                drawPath(back, wing, alpha * 0.18f); drawPath(fore, wing, alpha * 0.26f)
                return@withTransform
            }
            drawPath(back, under, alpha)
            if (hindSpot) drawCircle(mark, 0.07f, Offset(hind.x * 0.62f, hind.y * 0.6f), alpha * 0.8f)
            drawPath(fore, wing, alpha)
            for (b in band) drawPath(b, under, alpha * 0.75f, Stroke(0.045f, cap = StrokeCap.Round))
            drawCircle(under, spotSize * 1.5f, spot, alpha)
            drawCircle(mark, spotSize, spot, alpha)
            drawCircle(under, spotSize * 0.42f, spot, alpha)
        }
        withTransform({ translate(center.x, center.y); scale(radius, radius, Offset.Zero) }) {
            val fur = if (ghost) wing else lerp(wing, Color.White, 0.35f)
            val a = if (ghost) alpha * 0.3f else alpha
            for (side in intArrayOf(1, -1)) withTransform({ scale(side.toFloat(), 1f, Offset.Zero) }) {
                drawPath(antenna, fur, a, Stroke(if (feathered) 0.06f else 0.028f, cap = StrokeCap.Round))
            }
            drawOval(fur, Offset(-0.075f, -0.05f), Size(0.15f, 0.62f), a)
            drawOval(fur, Offset(-0.1f, -0.32f), Size(0.2f, 0.36f), a)
            drawCircle(fur, 0.085f, Offset(0f, -0.36f), a)
            if (!ghost) for (i in 0..2) drawLine(under, Offset(-0.06f, 0.14f + 0.12f * i), Offset(0.06f, 0.14f + 0.12f * i), 0.03f, StrokeCap.Round, alpha = alpha * 0.7f)
        }
    }

    companion object {
        private val cache = HashMap<Int, Moth>()
        fun of(seed: Int) = cache.getOrPut(seed) { Moth(seed) }

        /** Wing, underwing and eyespot for the collected species. */
        private val palettes = listOf(
            Triple(0xFFE8C48A, 0xFFA85B3F, 0xFF2B1E1A), Triple(0xFF9CC5B0, 0xFF3F6F68, 0xFFF3EAD7), Triple(0xFFD98E8E, 0xFF7D4A66, 0xFFFFD9A0),
            Triple(0xFF8FA9D9, 0xFF45548C, 0xFFF3EAD7), Triple(0xFFE6D36F, 0xFF85722F, 0xFF33291A), Triple(0xFFC7A6E0, 0xFF66508C, 0xFFFFE2A0),
            Triple(0xFFF0A35E, 0xFF96452E, 0xFFF3EAD7), Triple(0xFFA9C46C, 0xFF547237, 0xFFF3EAD7), Triple(0xFFE9E2D0, 0xFF8A8374, 0xFFD95F4B),
            Triple(0xFF7FB8C9, 0xFF2F6C80, 0xFFFFC24B),
        ).map { (a, b, c) -> Triple(Color(a), Color(b), Color(c)) }

        fun palette(id: Int) = palettes[(id * 7) % palettes.size]
    }
}

/** Moths for the field guide take their seeds from here, clear of the ones used for the swarm. */
fun speciesSeed(level: Int) = 5000 + level

@Composable
fun Specimen(level: Int, caught: Boolean, modifier: Modifier = Modifier, flap: Float = 1f) {
    val moth = remember(level) { Moth.of(speciesSeed(level)) }
    val (wing, under, mark) = Moth.palette(level)
    Canvas(modifier) {
        with(moth) { draw(Offset(size.width / 2, size.height * 0.48f), size.minDimension * 0.47f, flap, if (caught) wing else Night.dim, under, mark, ghost = !caught) }
    }
}
