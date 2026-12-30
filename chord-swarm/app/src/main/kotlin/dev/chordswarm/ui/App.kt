package dev.chordswarm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chordswarm.GameModel
import dev.chordswarm.Screen
import dev.chordswarm.core.Stage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun App(model: GameModel) {
    val resources = LocalResources.current
    val glyphs = remember { Glyphs(monoTypeface(resources)) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            // Long gaps (a paused app, a slow frame) must not teleport the bugs.
            if (last != 0L) model.tick(((now - last) / 1_000_000f).coerceIn(0f, 50f))
            last = now
        }
    }
    CompositionLocalProvider(LocalGlyphs provides glyphs) {
        NightTheme {
            Box(Modifier.fillMaxSize().background(Night.sky).windowInsetsPadding(WindowInsets.safeDrawing)) {
                val screen = model.screen
                BackHandler(screen !is Screen.Home) {
                    if (screen is Screen.Play && !model.paused) model.pause() else model.home()
                }
                when (screen) {
                    Screen.Home -> HomeScreen(model)
                    Screen.Chart -> ChartScreen(model)
                    Screen.Options -> OptionsScreen(model)
                    is Screen.Learn -> LearnScreen(model, screen)
                    is Screen.Play -> PlayScreen(model, screen)
                    is Screen.Result -> ResultScreen(model, screen)
                }
            }
        }
    }
}

@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Button(onClick, modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Night.lamp, contentColor = Night.sky)) {
        Text(text, style = Type.strong)
    }

@Composable
fun SideButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    OutlinedButton(onClick, modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Night.line), colors = ButtonDefaults.outlinedButtonColors(contentColor = Night.moonlight)) {
        Text(text, style = Type.strong, maxLines = 1)
    }

enum class Icon { BACK, PAUSE }

@Composable
fun IconAction(icon: Icon, label: String, onClick: () -> Unit) = IconButton(onClick) {
    Canvas(Modifier.size(24.dp).semantics { contentDescription = label }) {
        val u = size.width / 24
        val w = 2.4f * u
        when (icon) {
            Icon.BACK -> {
                val p = Path().apply { moveTo(14 * u, 5 * u); lineTo(7 * u, 12 * u); lineTo(14 * u, 19 * u) }
                drawPath(p, Night.moonlight, style = Stroke(w, cap = StrokeCap.Round))
            }
            Icon.PAUSE -> for (x in listOf(8.5f, 15.5f)) drawLine(Night.moonlight, Offset(x * u, 6 * u), Offset(x * u, 18 * u), 3 * u, StrokeCap.Round)
        }
    }
}

@Composable
fun ScreenTitle(title: String, onBack: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    IconAction(Icon.BACK, "Back", onBack)
    Text(title, style = Type.heading)
}

@Composable
fun Stars(count: Int, modifier: Modifier = Modifier, size: Int = 14) = Row(
    modifier.semantics { contentDescription = "$count of 3 stars" }, horizontalArrangement = Arrangement.spacedBy((size / 5).dp),
) {
    repeat(3) { i ->
        Canvas(Modifier.size(size.dp)) {
            val r = this.size.minDimension / 2
            val p = Path()
            for (k in 0 until 10) {
                val a = -PI / 2 + k * PI / 5
                val d = if (k % 2 == 0) r else r * 0.45f
                val x = center.x + d * cos(a).toFloat(); val y = center.y + d * sin(a).toFloat()
                if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            if (i < count) drawPath(p, Night.lamp) else drawPath(p, Night.line, style = Stroke(1.2.dp.toPx()))
        }
    }
}

/** Three dots that fill as a key is learned. */
@Composable
fun StageDots(stage: Stage, color: Color, modifier: Modifier = Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    repeat(3) { i -> Box(Modifier.size(6.dp).background(if (i < stage.ordinal) color else Night.line, CircleShape)) }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Column(modifier.background(Night.panel, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) { content() }
