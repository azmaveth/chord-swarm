package dev.chordswarm.ui

import android.graphics.Typeface
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import dev.chordswarm.R
import dev.chordswarm.core.Button
import dev.chordswarm.core.Chord
import dev.chordswarm.core.Finger

/** A garden at night, lit by one lamp. */
object Night {
    val sky = Color(0xFF0F1720)
    val panel = Color(0xFF182530)
    val raised = Color(0xFF233441)
    val line = Color(0xFF3A5062)
    val dim = Color(0xFF9DB0BF)
    val moonlight = Color(0xFFF3EAD7)
    val lamp = Color(0xFFFFD98A)
    val ember = Color(0xFFFF7A5C)
}

val Finger.color: Color
    get() = when (this) {
        Finger.THUMB -> Color(0xFFC9B6FF)
        Finger.INDEX -> Color(0xFFFFC24B)
        Finger.MIDDLE -> Color(0xFF6CC8FF)
        Finger.RING -> Color(0xFFFF8A7A)
        Finger.PINKY -> Color(0xFF7FE0A8)
    }

/** The finger that sets a key apart: whatever joins the held space, tab or backspace. */
val Chord.color: Color
    get() {
        val moving = buttons.filter { it.finger != Finger.THUMB && it.finger != Finger.INDEX }
        return (moving.firstOrNull() ?: buttons.firstOrNull() ?: Button.M1).finger.color
    }

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: FontWeight, style: FontStyle = FontStyle.Normal) =
    Font(res, weight, style, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val Serif = FontFamily(
    variable(R.font.alegreya, FontWeight.Medium), variable(R.font.alegreya, FontWeight.Bold),
    variable(R.font.alegreya_italic, FontWeight.Medium, FontStyle.Italic),
)
val Sans = FontFamily(Font(R.font.alegreya_sans_medium, FontWeight.Medium), Font(R.font.alegreya_sans_bold, FontWeight.Bold))
val Mono = FontFamily(variable(R.font.jetbrains_mono, FontWeight.Bold))

object Type {
    val title = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 40.sp)
    val heading = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp)
    val latin = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic, fontSize = 18.sp, lineHeight = 22.sp)
    val body = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp)
    /** Centred lines of similar length, so no word is left on a line of its own. */
    val centred = body.copy(textAlign = TextAlign.Center, lineBreak = LineBreak.Heading)
    val strong = body.copy(fontWeight = FontWeight.Bold)
    val small = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 19.sp)
    val number = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 30.sp)
}

/** The same mono face for drawing on a canvas. */
fun monoTypeface(resources: android.content.res.Resources): Typeface {
    val font = android.graphics.fonts.Font.Builder(resources, R.font.jetbrains_mono).setFontVariationSettings("'wght' 700").build()
    return Typeface.CustomFallbackBuilder(android.graphics.fonts.FontFamily.Builder(font).build()).build()
}

@Composable
fun NightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Night.lamp, onPrimary = Night.sky, background = Night.sky, onBackground = Night.moonlight,
            surface = Night.panel, onSurface = Night.moonlight, surfaceVariant = Night.raised, onSurfaceVariant = Night.dim, outline = Night.line,
        ),
    ) {
        CompositionLocalProvider(LocalTextStyle provides Type.body, LocalContentColor provides Night.moonlight, content = content)
    }
}
