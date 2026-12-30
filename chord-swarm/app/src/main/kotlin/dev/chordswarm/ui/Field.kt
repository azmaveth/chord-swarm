package dev.chordswarm.ui

import android.graphics.Canvas as NativeCanvas
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import dev.chordswarm.GameModel
import dev.chordswarm.core.Enemy
import dev.chordswarm.core.Engine
import dev.chordswarm.core.Keys
import dev.chordswarm.core.Kind
import dev.chordswarm.core.Layout
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Breaks a phrase into lines that fit, keeping each space at the end of its line so it is still seen and typed. */
fun wrap(text: String, max: Int): List<IntRange> {
    val lines = mutableListOf<IntRange>()
    var start = 0
    while (text.length - start > max) {
        val space = text.lastIndexOf(' ', start + max - 1)
        val end = if (space <= start) start + max - 1 else space
        lines += start..end
        start = end + 1
    }
    if (start < text.length) lines += start..text.lastIndex
    return lines
}

@Composable
fun Field(model: GameModel, engine: Engine, level: Int?, modifier: Modifier) {
    val glyphs = LocalGlyphs.current
    val stars = remember { List(46) { Triple(Random.nextFloat(), Random.nextFloat() * 0.85f, 0.4f + Random.nextFloat()) } }
    Canvas(modifier.clipToBounds()) {
        model.frame // redraw every frame
        val sparks = model.sparks
        val lampY = size.height - 26.dp.toPx()
        val top = 34.dp.toPx()
        fun at(x: Float, y: Float) = Offset(x * size.width, top + y * (lampY - top))
        val light = 0.35f + 0.65f * engine.shield / engine.rules.shield

        val glow = if (engine.jammed) lerp(Night.lamp, Night.ember, 0.8f) else Night.lamp
        drawRect(Brush.radialGradient(listOf(glow.copy(alpha = 0.34f * light), Color.Transparent), Offset(size.width / 2, size.height * 1.02f), size.height * 0.72f))
        for ((i, s) in stars.withIndex()) {
            val twinkle = 0.25f + 0.2f * sin(sparks.time / 900f + i)
            drawCircle(Night.moonlight, s.third.dp.toPx(), Offset(s.first * size.width, s.second * size.height), twinkle)
        }
        if (sparks.flash > 0.02f) drawRect(Night.ember, alpha = 0.28f * sparks.flash)

        val focus = engine.focus
        if (focus != null) {
            // The lamp follows the bug whose chord is on the pad.
            sparks.aim(focus.drawX, focus.y)
            val from = at(0.5f, 1f)
            val to = at(sparks.beamX, sparks.beamY)
            val spread = 34.dp.toPx()
            val cone = Path().apply { moveTo(from.x, from.y); lineTo(to.x - spread, to.y); lineTo(to.x + spread, to.y); close() }
            drawPath(cone, Brush.linearGradient(listOf(glow.copy(alpha = 0.26f * light), glow.copy(alpha = 0.04f)), from, to))
        }
        translate(left = sparks.shakeX * 6.dp.toPx()) {
            for (z in sparks.zaps) {
                val a = z.left / 180f
                drawLine(z.color, at(0.5f, 1f), at(z.x, z.y), 5.dp.toPx() * a, StrokeCap.Round, alpha = 0.35f * a)
                drawLine(Color.White, at(0.5f, 1f), at(z.x, z.y), 1.6.dp.toPx() * a, StrokeCap.Round, alpha = 0.9f * a)
            }
            // Lowest last, so the most urgent bug is on top.
            for (e in engine.enemies.sortedBy { it.y }) bug(glyphs, engine, e, at(e.drawX, e.y), e === focus, level)
            for (d in sparks.dust) drawCircle(d.color, d.size.dp.toPx() * (0.4f + 0.6f * d.left / d.life), at(d.x, d.y), d.left / d.life)
            for (n in sparks.notes) drawIntoCanvas {
                val px = (if (n.big) 24 else 17).dp.toPx()
                val at = at(n.x, n.y)
                val half = glyphs.width(n.text, px) / 2
                val x = at.x.coerceIn(half, (size.width - half).coerceAtLeast(half))
                glyphs.drawLine(it.nativeCanvas, n.text, x, at.y, px) { n.color.copy(alpha = (n.left / 500f).coerceIn(0f, 1f)).toArgb() }
            }
        }
        lights(engine, lampY, sparks.time)
    }
}

/** One bulb per life, on a string along the bottom. */
private fun DrawScope.lights(engine: Engine, y: Float, time: Float) {
    val n = engine.rules.shield
    val sag = 9.dp.toPx()
    fun line(x: Float) = y - 6.dp.toPx() + sag * (1 - 4 * (x / size.width - 0.5f) * (x / size.width - 0.5f))
    val wire = Path().apply {
        moveTo(0f, line(0f))
        for (i in 1..24) lineTo(size.width * i / 24, line(size.width * i / 24))
    }
    drawPath(wire, Night.line, style = Stroke(1.5.dp.toPx()))
    for (i in 0 until n) {
        val x = size.width * (i + 0.5f) / n
        val c = Offset(x, line(x) + 8.dp.toPx())
        // Bulbs go out from the edges inward, so the middle one is the last.
        val rank = (0 until n).sortedBy { abs(it - (n - 1) / 2f) }.indexOf(i)
        val on = rank < engine.shield
        val color = if (engine.jammed) Night.ember else Night.lamp
        if (on) {
            val flicker = if (engine.jammed) 0.5f + 0.5f * abs(sin(time / 60f + i)) else 0.94f + 0.06f * sin(time / 230f + i * 2)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f * flicker), Color.Transparent), c, 26.dp.toPx()), 26.dp.toPx(), c)
            drawCircle(lerp(color, Color.White, 0.4f), 5.5.dp.toPx(), c, flicker)
        } else drawCircle(Night.line, 5.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
        drawLine(Night.line, Offset(x, line(x)), Offset(x, c.y - 4.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
    }
}

private fun DrawScope.bug(glyphs: Glyphs, engine: Engine, e: Enemy, at: Offset, focused: Boolean, level: Int?) {
    val boss = e.kind == Kind.BOSS
    val radius = (if (boss) 66 else 33).dp.toPx()
    val flap = 0.62f + 0.38f * sin(e.ageMs / (if (boss) 210f else 95f) + e.seed)
    val fade = (e.ageMs / 350f).coerceIn(0f, 1f)
    if (boss) {
        val id = level ?: (1 + e.seed % 26)
        val (wing, under, mark) = Moth.palette(id)
        with(Moth.of(speciesSeed(id))) { draw(at, radius, flap, wing, under, mark, fade) }
    } else {
        val color = (if (e.kind == Kind.CHORD) Night.lamp else Layout.chord(e.text[0])!!.color)
        with(Moth.of(e.seed % 40)) { draw(at, radius, flap, lerp(color, Night.sky, 0.3f), lerp(color, Night.sky, 0.66f), Night.moonlight, fade) }
    }

    val px = (if (boss) 21 else if (e.kind == Kind.WORD) 23 else 27).dp.toPx()
    val lines = wrap(e.text, 24)
    val lineHeight = px * 1.42f
    val width = lines.maxOf { glyphs.width(e.text.substring(it), px) }
    val pad = 8.dp.toPx()
    val plate = Size(width + pad * 2, lineHeight * lines.size + pad * 0.5f)
    val left = (at.x - plate.width / 2).coerceIn(2f, (size.width - plate.width - 2f).coerceAtLeast(2f))
    val topY = at.y + radius * (if (boss) 0.86f else 0.74f)
    val corner = CornerRadius(8.dp.toPx())
    drawRoundRect(Night.sky, Offset(left, topY), plate, corner, alpha = 0.9f * fade)
    val edge = when { focused && engine.jammed -> Night.ember; focused -> Night.lamp; e.kind == Kind.CHORD -> Night.lamp.copy(alpha = 0.5f); else -> Night.line }
    drawRoundRect(edge, Offset(left, topY), plate, corner, style = Stroke((if (focused) 2 else 1).dp.toPx()), alpha = fade)
    drawIntoCanvas { c ->
        lines.forEachIndexed { n, range ->
            val base = topY + pad * 0.25f + lineHeight * n + px * 1.05f
            var x = left + plate.width / 2 - glyphs.width(e.text.substring(range), px) / 2
            for (i in range) {
                val ch = e.text[i]
                val w = glyphs.width(ch, px)
                letter(c.nativeCanvas, glyphs, e, i, ch, x + w / 2, base, px, focused, fade)
                x += w
            }
        }
    }
}

private fun DrawScope.letter(c: NativeCanvas, glyphs: Glyphs, e: Enemy, i: Int, ch: Char, x: Float, base: Float, px: Float, focused: Boolean, fade: Float) {
    val own = Layout.chord(ch)?.color ?: Night.moonlight
    val next = focused && i == e.typed
    val color = when {
        i < e.typed -> Night.line
        // Spaces inside a phrase only stand out when it is their turn.
        ch == ' ' && !next && e.kind != Kind.SOLO -> Night.line
        next -> Color.White
        else -> own
    }
    glyphs.draw(c, ch, x, base, px, color.copy(alpha = color.alpha * fade).toArgb())
    if (next && e.kind != Kind.SOLO) {
        val half = glyphs.width(ch, px) * 0.42f
        drawLine(own, Offset(x - half, base + px * 0.24f), Offset(x + half, base + px * 0.24f), 3.dp.toPx(), StrokeCap.Round)
    }
}
