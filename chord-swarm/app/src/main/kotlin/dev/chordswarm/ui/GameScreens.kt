package dev.chordswarm.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.chordswarm.GameModel
import dev.chordswarm.Screen
import dev.chordswarm.core.Coach
import dev.chordswarm.core.Keys
import dev.chordswarm.core.Layout
import dev.chordswarm.core.Lesson
import dev.chordswarm.core.Stage

/** What to press, in words, above the pad that shows it. */
@Composable
private fun Prompt(text: String, glyph: String, color: Color, dots: (@Composable () -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
        if (glyph.isNotEmpty()) Column(Modifier.padding(end = 12.dp).widthIn(min = 64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KeyText(glyph, if (glyph.length > 1) 24.dp else 36.dp, color)
            dots?.invoke()
        }
        Text(text, style = Type.body, modifier = Modifier.weight(1f))
    }

// ---- learn

@Composable
fun LearnScreen(model: GameModel, screen: Screen.Learn) {
    model.version
    val lesson = screen.lesson
    val target = lesson.current ?: return
    val meeting = lesson.part == Lesson.Part.MEET
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenTitle(screen.level.title, model::home) }
            Text(
                if (meeting) "${lesson.meetNumber} of ${lesson.targets.size}" else "Mixed ${lesson.mixDone + 1} of ${lesson.mixTotal}",
                style = Type.body, color = Night.dim,
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            if (meeting && lesson.meetNumber == 1 && lesson.reps == 0 && lesson.message == null) {
                Text(screen.level.tip, style = Type.centred, color = Night.dim, modifier = Modifier.padding(bottom = 20.dp))
            }
            KeyText(target.text, if (target.isWord) 84.dp else 120.dp, target.chord.color)
            if (!target.isWord && Keys.name(target.text[0]) != target.text) Text(Keys.name(target.text[0]), style = Type.latin, color = Night.dim)
            Spacer(Modifier.height(20.dp))
            if (meeting) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(Lesson.REPS) { i -> Box(Modifier.size(14.dp).background(if (i < lesson.reps) target.chord.color else Night.raised, CircleShape)) }
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp, 10.dp, 16.dp, 14.dp)) {
                val text = lesson.message ?: when {
                    lesson.hintVisible -> Coach.describe(target)
                    else -> "Try it from memory first."
                }
                Text(text, Modifier.fillMaxWidth().heightIn(min = 52.dp), color = if (lesson.message != null) Night.lamp else Night.moonlight, style = Type.centred)
                Spacer(Modifier.height(8.dp))
                ChordPad(target.chord.takeIf { lesson.hintVisible }, Modifier.fillMaxWidth().height(262.dp), onChord = model::press)
                Spacer(Modifier.height(10.dp))
                SideButton("Skip to the swarm", Modifier.fillMaxWidth()) { model.play(screen.level) }
            }
        }
    }
}

// ---- play

@Composable
fun PlayScreen(model: GameModel, screen: Screen.Play) {
    val engine = screen.engine
    // Read through derived state, so the numbers recompose when they change and not on every frame.
    val hud by remember(engine) { derivedStateOf { model.frame; Triple(engine.score, engine.multiplier, engine.waveNumber) } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(Icon.PAUSE, "Pause", model::pause)
                Text("${hud.first}", style = Type.number, modifier = Modifier.padding(start = 4.dp))
                if (hud.second > 1) Text("×${hud.second}", style = Type.heading, color = Night.lamp, modifier = Modifier.padding(start = 10.dp))
                Spacer(Modifier.weight(1f))
                Text(engine.waveCount?.let { "Wave ${hud.third.coerceAtLeast(1)} of $it" } ?: "Night shift", color = Night.dim)
            }
            Field(model, engine, screen.level?.id, Modifier.weight(1f).fillMaxWidth())
            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp, 8.dp, 16.dp, 14.dp)) {
                    val hint = model.hint
                    val advice = model.advice
                    val mark = hint?.target
                    val color = if (model.jammed) Night.ember else mark?.chord?.color ?: Night.dim
                    Prompt(
                        when {
                            model.jammed -> (advice?.let { "$it " } ?: "") + "Backspace to clear."
                            advice != null -> advice
                            hint == null -> "Here they come."
                            hint.visible -> Coach.describe(hint.target)
                            else -> "From memory."
                        },
                        mark?.text ?: "", color,
                    ) { if (hint != null && !model.jammed) StageDots(hint.stage, color) }
                    Spacer(Modifier.height(6.dp))
                    ChordPad(mark?.chord?.takeIf { hint.visible }, Modifier.fillMaxWidth().height(230.dp), onChord = model::press)
                }
            }
        }
        model.banner?.let { b ->
            Column(Modifier.align(Alignment.TopCenter).padding(top = 150.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(b.title, style = Type.title, textAlign = TextAlign.Center)
                Text(b.subtitle, style = Type.latin, color = Night.lamp)
            }
        }
        if (model.paused) Column(
            Modifier.fillMaxSize().background(Night.sky.copy(alpha = 0.93f)).padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Paused", style = Type.title)
            Text(
                if (model.keyboard == null) "No keyboard is connected. Press down on the Twiddler's joystick to wake it, or tap the pad on screen." else "Press space to carry on.",
                style = Type.centred, color = Night.dim,
            )
            MainButton("Resume", Modifier.fillMaxWidth(), model::resume)
            SideButton("Start again", Modifier.fillMaxWidth()) { model.play(screen.level) }
            SideButton("Leave", Modifier.fillMaxWidth(), model::home)
        }
    }
}

// ---- result

@Composable
fun ResultScreen(model: GameModel, screen: Screen.Result) {
    val (level, engine, outcome) = screen
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(900)) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            if (level != null && engine.won) {
                Text(if (outcome.firstCatch) "New in your field guide" else "Caught again", color = Night.dim)
                Specimen(level.id, true, Modifier.size(210.dp).alpha(appear.value), flap = 0.4f + 0.6f * appear.value)
                Text(level.bug.name, style = Type.title, textAlign = TextAlign.Center)
                Text(level.bug.latin, style = Type.latin, color = Night.lamp)
                Text(level.bug.note, style = Type.centred, color = Night.dim, modifier = Modifier.padding(top = 6.dp))
                Stars(outcome.stars, Modifier.padding(top = 16.dp), size = 34)
                if (outcome.stars < 3) Text(
                    if (engine.accuracy < 0.95) "Three stars: 95% accuracy" else "Three stars: keep four bulbs lit",
                    style = Type.small, color = Night.dim, modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                Text(if (level == null) "The night is over" else "The lamp went out", style = Type.title, textAlign = TextAlign.Center)
                Text(
                    when {
                        level != null -> "The swarm will fly a little slower next time."
                        outcome.newBest -> "Wave ${engine.waveNumber}. That is your best night yet."
                        else -> "Wave ${engine.waveNumber}. Your best is ${model.profile.bestEndless} points."
                    },
                    style = Type.centred, color = Night.dim, modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Figure("${engine.score}", "points")
                Figure("%.0f".format(engine.wpm), "words a minute")
                Figure("%.0f%%".format(engine.accuracy * 100), "accuracy")
            }
            Review(engine.missedKeys, engine.confusions)
        }
        Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val again = level == null || !engine.won
            MainButton(if (again) "Try again" else if (level.id == dev.chordswarm.core.Curriculum.levels.size) "Done" else "Next level", Modifier.fillMaxWidth()) { model.next(screen) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!again) SideButton("Play again", Modifier.weight(1f)) { model.play(level) }
                else if (level != null) SideButton("Go over the keys", Modifier.weight(1f)) { model.start(level) }
                SideButton("Field guide", Modifier.weight(1f), model::home)
            }
            Text(
                if (again) "Space to try again" else "Space for the next one, backspace to repeat",
                style = Type.small, color = Night.dim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Figure(value: String, label: String) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = Type.number)
    Text(label, style = Type.small, color = Night.dim)
}

/** The keys that went wrong most, with what was pressed instead. */
@Composable
private fun Review(missed: Map<String, Int>, confusions: Map<Pair<Char, Char>, Int>) {
    val worst = missed.entries.sortedByDescending { it.value }.take(3)
    if (worst.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 22.dp).background(Night.panel, RoundedCornerShape(16.dp)).padding(16.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Worth another look", style = Type.strong)
        for ((key, count) in worst) Row(verticalAlignment = Alignment.CenterVertically) {
            val target = Layout.target(key)
            Box(Modifier.widthIn(min = 40.dp)) { KeyText(key, 24.dp, target.chord.color) }
            val instead = confusions.entries.filter { it.key.first.toString() == key }.maxByOrNull { it.value }?.key?.second
            Text(
                buildAnnotatedString {
                    append(Coach.describe(target))
                    withStyle(SpanStyle(color = Night.dim)) {
                        append(if (count == 1) " Missed once" else " Missed $count times")
                        if (instead != null && Layout.chord(instead) != null) append(", you pressed ${Keys.name(instead)}")
                        append(".")
                    }
                },
                style = Type.small, modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }
    }
}
