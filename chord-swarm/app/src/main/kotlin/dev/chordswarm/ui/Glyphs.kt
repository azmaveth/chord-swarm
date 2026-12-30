package dev.chordswarm.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import dev.chordswarm.core.Keys

/** Draws keys in a row, with proper symbols for the ones the font does not have. */
class Glyphs(face: Typeface) {
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textAlign = Paint.Align.CENTER }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    fun width(c: Char, size: Float): Float = when {
        c in ICONS -> 0.72f * size
        Keys.glyph(c).length > 1 -> (0.4f * Keys.glyph(c).length + 0.25f) * size
        else -> 0.62f * size
    }

    fun width(s: String, size: Float) = s.sumOf { width(it, size).toDouble() }.toFloat()

    /** [x] is the middle of the key's cell and [y] the baseline. */
    fun draw(canvas: Canvas, c: Char, x: Float, y: Float, size: Float, color: Int) {
        if (c in ICONS) return icon(canvas, c, x, y, size, color)
        val label = Keys.glyph(c)
        text.color = color
        text.textSize = if (label.length > 1) size * 0.66f else size
        canvas.drawText(label, x, if (label.length > 1) y - size * 0.06f else y, text)
    }

    fun drawLine(canvas: Canvas, s: String, centerX: Float, y: Float, size: Float, color: (Int) -> Int) {
        var x = centerX - width(s, size) / 2
        for ((i, c) in s.withIndex()) {
            val w = width(c, size)
            draw(canvas, c, x + w / 2, y, size, color(i))
            x += w
        }
    }

    private fun icon(canvas: Canvas, c: Char, x: Float, y: Float, size: Float, color: Int) {
        stroke.color = color
        stroke.strokeWidth = size * 0.095f
        val u = size * 0.1f
        val mid = y - 3.4f * u
        path.rewind()
        when (c) {
            ' ' -> {
                path.moveTo(x - 2.4f * u, y - 1.6f * u); path.lineTo(x - 2.4f * u, y); path.lineTo(x + 2.4f * u, y); path.lineTo(x + 2.4f * u, y - 1.6f * u)
            }
            Keys.BACKSPACE -> {
                path.moveTo(x - 3.2f * u, mid); path.lineTo(x - 1.3f * u, mid - 2.4f * u); path.lineTo(x + 3 * u, mid - 2.4f * u)
                path.lineTo(x + 3 * u, mid + 2.4f * u); path.lineTo(x - 1.3f * u, mid + 2.4f * u); path.close()
                path.moveTo(x - 0.3f * u, mid - 0.9f * u); path.lineTo(x + 1.5f * u, mid + 0.9f * u)
                path.moveTo(x + 1.5f * u, mid - 0.9f * u); path.lineTo(x - 0.3f * u, mid + 0.9f * u)
            }
            Keys.TAB -> {
                path.moveTo(x - 3 * u, mid); path.lineTo(x + 1.9f * u, mid)
                path.moveTo(x + 0.2f * u, mid - 1.7f * u); path.lineTo(x + 1.9f * u, mid); path.lineTo(x + 0.2f * u, mid + 1.7f * u)
                path.moveTo(x + 3 * u, mid - 2 * u); path.lineTo(x + 3 * u, mid + 2 * u)
            }
            Keys.ENTER -> {
                path.moveTo(x + 2.8f * u, mid - 2.4f * u); path.lineTo(x + 2.8f * u, mid + 0.8f * u); path.lineTo(x - 2.7f * u, mid + 0.8f * u)
                path.moveTo(x - 1 * u, mid - 0.9f * u); path.lineTo(x - 2.7f * u, mid + 0.8f * u); path.lineTo(x - 1 * u, mid + 2.5f * u)
            }
        }
        canvas.drawPath(path, stroke)
    }

    private companion object {
        const val ICONS = " \b\t\n"
    }
}

val LocalGlyphs = staticCompositionLocalOf<Glyphs> { error("no glyphs") }

/** A key or a word as a piece of layout. */
@Composable
fun KeyText(text: String, size: Dp, color: Color, modifier: Modifier = Modifier) {
    val glyphs = LocalGlyphs.current
    val density = LocalDensity.current
    val px = with(density) { size.toPx() }
    val width = remember(text, px) { with(density) { glyphs.width(text, px).toDp() } }
    val spoken = remember(text) { if (text.length == 1) Keys.name(text[0]) else text }
    ComposeCanvas(modifier.size(width, size * 1.2f).clearAndSetSemantics { contentDescription = spoken }) {
        drawIntoCanvas { c -> glyphs.drawLine(c.nativeCanvas, text, this.size.width / 2, px * 0.92f, px) { color.toArgb() } }
    }
}
