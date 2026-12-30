package dev.chordswarm.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chordswarm.core.Button
import dev.chordswarm.core.Chord
import dev.chordswarm.core.Column
import dev.chordswarm.core.Finger

/** Where the buttons sit on a pad of a given size, thumb keys on top and the finger grid below. */
private class PadShape(val size: Size) {
    private val gap = size.height * 0.03f
    private val row = (size.height - 5 * gap) / 5.1f
    private val knuckles = size.width * 0.17f
    private val cell = (size.width - knuckles) / 3

    fun rect(b: Button): Rect {
        val column = b.column ?: return (size.width / 4).let { w ->
            Rect(Offset(w * b.ordinal + gap / 2, 0f), Size(w - gap, row * 0.92f))
        }
        val y = row * 1.1f + gap + (b.finger.ordinal - 1) * (row + gap)
        return Rect(Offset(knuckles + cell * column.ordinal + gap / 2, y), Size(cell - gap, row))
    }

    fun at(p: Offset) = Button.entries.firstOrNull { rect(it).inflate(gap / 2).contains(p) }
}

/**
 * The Twiddler as you see it while typing: from behind, with your left hand's fingers coming in from the left. A bar
 * that stops early is a curled finger and one that goes all the way across is a reach.
 *
 * It is also a keyboard. Hold several buttons and let go, as on the real thing.
 */
@Composable
fun ChordPad(chord: Chord?, modifier: Modifier = Modifier, label: (Button) -> String? = { null }, onChord: (Chord) -> Unit) {
    val glyphs = LocalGlyphs.current
    val send by rememberUpdatedState(onChord)
    var held by remember { mutableStateOf(Chord.NONE) }
    // How far each finger reaches: -1 is off the pad, 0 to 2 are the columns.
    val reach = Finger.entries.drop(1).map { f ->
        val column = chord?.on(f)?.column
        animateFloatAsState(if (chord == null) -1f else column?.ordinal?.toFloat() ?: -0.55f, tween(140), label = f.label)
    }
    val description = if (chord == null) "Chord pad" else "Chord pad showing " + chord.buttons.joinToString(" and ") { it.code }

    Canvas(
        modifier.semantics { contentDescription = description }.pointerInput(Unit) {
            val shape = PadShape(Size(size.width.toFloat(), size.height.toFloat()))
            awaitEachGesture {
                var pressed = Chord.NONE
                do {
                    val event = awaitPointerEvent()
                    for (change in event.changes) {
                        if (change.changedToDown()) shape.at(change.position)?.let { pressed += it }
                        change.consume()
                    }
                    held = pressed
                } while (event.changes.any { it.pressed })
                held = Chord.NONE
                if (pressed != Chord.NONE) send(pressed)
            }
        },
    ) {
        val shape = PadShape(size)
        val corner = CornerRadius(10.dp.toPx())
        fun key(b: Button, r: Rect) {
            val wanted = chord != null && b in chord
            val down = b in held
            val color = b.finger.color
            drawRoundRect(
                when { down -> color; wanted -> lerp(Night.raised, color, 0.28f); else -> Night.raised },
                r.topLeft, r.size, corner,
            )
            if (wanted) drawRoundRect(color, r.topLeft, r.size, corner, style = Stroke(2.5.dp.toPx()))
        }
        fun text(b: Button, r: Rect) {
            val s = label(b) ?: if (b.finger == Finger.THUMB) b.name.lowercase().replaceFirstChar { it.uppercase() } else return
            val wanted = chord != null && b in chord
            val small = b.finger == Finger.THUMB
            val px = r.height * if (small) 0.42f else 0.62f
            val color = when { b in held -> Night.sky; wanted -> Color.White; else -> Night.dim.copy(alpha = 0.8f) }
            drawIntoCanvas { c -> glyphs.drawLine(c.nativeCanvas, s, r.center.x, r.center.y + px * 0.34f, px) { color.toArgb() } }
        }
        for (b in Button.entries) key(b, shape.rect(b))
        Button.rows.forEachIndexed { i, row ->
            val finger = Finger.entries[i + 1]
            val to = reach[i].value
            if (to <= -0.99f) return@forEachIndexed
            val first = shape.rect(row[0])
            val step = shape.rect(row[1]).left - first.left
            val busy = chord?.on(finger) != null
            val tip = first.center.x + step * to
            val thick = first.height * if (busy) 0.5f else 0.34f
            drawRoundRect(
                finger.color.copy(alpha = if (busy) 0.9f else 0.3f),
                Offset(-thick, first.center.y - thick / 2), Size((tip + thick * 1.05f + thick).coerceAtLeast(thick * 2), thick), CornerRadius(thick / 2),
            )
            if (busy) drawCircle(Color.White.copy(alpha = 0.9f), thick * 0.27f, Offset(tip + thick * 0.5f, first.center.y))
        }
        for (b in Button.entries) if (chord == null || b !in chord || b.finger == Finger.THUMB) text(b, shape.rect(b))
    }
}

/** The key each button gives on its own. */
fun singleKey(b: Button): String? = if (b.column == null) null else dev.chordswarm.core.Layout.output(Chord.of(b))
