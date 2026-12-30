package dev.chordswarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.chordswarm.GameModel
import dev.chordswarm.core.Button
import dev.chordswarm.core.Chapter
import dev.chordswarm.core.Coach
import dev.chordswarm.core.Curriculum
import dev.chordswarm.core.Finger
import dev.chordswarm.core.Keys
import dev.chordswarm.core.Layout
import dev.chordswarm.core.Level
import dev.chordswarm.core.Settings
import dev.chordswarm.core.Stage
import dev.chordswarm.core.Target

private val whole: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

// ---- home

@Composable
fun HomeScreen(model: GameModel) {
    model.version
    val profile = model.profile
    var open by remember { mutableStateOf<Level?>(null) }
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 28.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = whole) {
            Column {
                Text("Chord Swarm", style = Type.title)
                KeyboardLine(model.keyboard)
            }
        }
        item(span = whole) { NextCard(profile.nextLevel, profile.finished) { model.start(profile.nextLevel) } }
        item(span = whole) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SideButton("Night shift", Modifier.weight(1f)) { model.play(null) }
                SideButton("Chord chart", Modifier.weight(1f), model::chart)
            }
        }
        item(span = whole) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(summary(model), style = Type.small, color = Night.dim, modifier = Modifier.weight(1f))
                TextButton(model::options) { Text("Options", style = Type.strong, color = Night.lamp) }
            }
        }
        for (chapter in Chapter.entries) {
            item(span = whole, key = chapter.name) {
                Column(Modifier.padding(top = 14.dp)) {
                    Text(chapter.title, style = Type.heading)
                    Text(chapter.about, style = Type.small, color = Night.dim)
                }
            }
            items(Curriculum.levels.filter { it.chapter == chapter }, key = { it.id }) { level ->
                LevelCard(level, profile.results[level.id]?.stars, level == profile.nextLevel) { open = level }
            }
        }
    }
    open?.let { level -> LevelDialog(model, level) { open = null } }
}

private fun summary(model: GameModel): String {
    val p = model.profile
    if (p.presses == 0) return "Your first level takes about four minutes."
    val known = p.mastery.stats.values.count { it.stage >= Stage.KNOWN }
    return buildList {
        val streak = p.streak(model.today)
        if (streak > 1) add("$streak nights in a row")
        if (p.bestWpm > 0) add("best ${"%.0f".format(p.bestWpm)} wpm")
        add(if (known == 1) "1 key known by heart" else "$known keys known by heart")
        if (p.bestEndless > 0) add("night shift ${p.bestEndless}")
    }.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
}

@Composable
private fun KeyboardLine(name: String?) = Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(8.dp).background(if (name != null) Finger.PINKY.color else Night.line, CircleShape))
    Text(
        if (name != null) "$name connected" else "No keyboard connected. The pad on screen works too.",
        style = Type.small, color = Night.dim, modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun NextCard(level: Level, finished: Boolean, onStart: () -> Unit) =
    Column(Modifier.fillMaxWidth().background(Night.panel, RoundedCornerShape(20.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (finished) "The guide is complete" else "Level ${level.id}", color = Night.dim)
                Text(level.title, style = Type.heading)
                KeyRow(level, 24)
            }
            Specimen(level.id, finished, Modifier.size(104.dp))
        }
        Spacer(Modifier.height(12.dp))
        MainButton(if (finished) "Play it again" else "Start, or press space", Modifier.fillMaxWidth(), onStart)
    }

@Composable
private fun KeyRow(level: Level, size: Int) = Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy((size / 3).dp)) {
    for (t in level.targets) KeyText(t.text, size.dp, t.chord.color)
}

@Composable
private fun LevelCard(level: Level, stars: Int?, next: Boolean, onClick: () -> Unit) = Column(
    Modifier.clip(RoundedCornerShape(14.dp)).background(Night.panel)
        .then(if (next) Modifier.border(1.5.dp, Night.lamp, RoundedCornerShape(14.dp)) else Modifier)
        .clickable(role = Role.Button, onClickLabel = "Open level ${level.id}", onClick = onClick).padding(8.dp).fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Specimen(level.id, stars != null, Modifier.fillMaxWidth().height(70.dp))
    Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) {
        Text(if (stars != null) level.bug.name else level.title, style = Type.small, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
    Spacer(Modifier.height(4.dp))
    if (stars != null) Stars(stars) else Text("Level ${level.id}", style = Type.small, color = Night.dim)
}

@Composable
private fun LevelDialog(model: GameModel, level: Level, onClose: () -> Unit) = Dialog(onClose) {
    val result = model.profile.results[level.id]
    val skipped = Curriculum.levels.take(level.id - 1).filter { it.id !in model.profile.results && (level.chapter != Chapter.WORDS || it.chapter <= Chapter.HOLD || it.chapter == Chapter.WORDS) }
    Column(
        Modifier.background(Night.panel, RoundedCornerShape(22.dp)).verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Specimen(level.id, result != null, Modifier.size(130.dp))
        if (result != null) {
            Text(level.bug.name, style = Type.heading)
            Text(level.bug.latin, style = Type.latin, color = Night.lamp)
            Text(level.bug.note, style = Type.centred, color = Night.dim)
            Stars(result.stars, size = 22)
            Text("Best ${result.score} points", style = Type.small, color = Night.dim)
        } else Text("Level ${level.id}: ${level.title}", style = Type.heading, textAlign = TextAlign.Center)
        KeyRow(level, 26)
        Text(level.tip, style = Type.centred)
        if (skipped.isNotEmpty() && result == null) Text(
            "This also uses keys from ${skipped.size} earlier ${if (skipped.size == 1) "level" else "levels"} you have not cleared.",
            style = Type.small, color = Night.lamp, textAlign = TextAlign.Center,
        )
        MainButton("Learn the keys", Modifier.fillMaxWidth()) { onClose(); model.start(level) }
        SideButton("Straight to the swarm", Modifier.fillMaxWidth()) { onClose(); model.play(level) }
    }
}

// ---- chart

private class Group(val title: String, val targets: List<Target>)

private val groups: List<Group> = run {
    val keys = Curriculum.levels.filter { it.chapter != Chapter.WORDS }.flatMap { it.keys.toList() }.filter { it !in Curriculum.CAPITALS }.map(Layout::target)
    // The far corners of the Num layer are not in any level, but belong on a chart.
    val extra = listOf(Keys.DELETE, Keys.HOME, Keys.END, Keys.PAGE_UP, Keys.PAGE_DOWN).map(Layout::target)
    fun held(b: Button) = keys.filter { it.chord.size > 1 && b in it.chord }.sortedBy { it.chord.size * 100_000 + it.chord.mask }
    listOf(
        Group("On their own", Button.rows.flatten().mapNotNull(::singleKey).map(Layout::target)),
        Group("Hold space", held(Button.M1)),
        Group("Hold tab", held(Button.L1).filter { Button.NUM !in it.chord }),
        Group("Hold backspace", held(Button.R1)),
        Group("Hold Num", held(Button.NUM) + extra),
        Group("Word chords (stage 2)", Layout.wordChords.map(Layout::word)),
    )
}

@Composable
fun ChartScreen(model: GameModel) {
    model.version
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Chord chart", model::home)
        LazyVerticalGrid(
            GridCells.Fixed(6), Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (group in groups) {
                item(span = whole) { Text(group.title, style = Type.strong, modifier = Modifier.padding(top = 10.dp)) }
                items(group.targets) { t -> ChartKey(t, model.profile.mastery[t.text].stage, t == model.charted) { model.chartShow(t) } }
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp, 10.dp, 16.dp, 14.dp)) {
                val t = model.charted
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (t != null) {
                        Box(Modifier.padding(end = 14.dp)) { KeyText(t.text, if (t.isWord) 24.dp else 34.dp, t.chord.color) }
                        Column {
                            Text(Coach.describe(t))
                            Text("Press any chord to see it here.", style = Type.small, color = Night.dim)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                ChordPad(t?.chord, Modifier.fillMaxWidth().height(230.dp), label = ::singleKey, onChord = model::press)
            }
        }
    }
}

@Composable
private fun ChartKey(t: Target, stage: Stage, chosen: Boolean, onClick: () -> Unit) = Column(
    Modifier.clip(RoundedCornerShape(10.dp)).background(if (chosen) lerp(Night.raised, t.chord.color, 0.3f) else Night.panel)
        .clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp).fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    KeyText(t.text, if (t.glyph.length > 1) 19.dp else 24.dp, t.chord.color, Modifier.height(29.dp))
    StageDots(stage, t.chord.color)
}

// ---- options

@Composable
fun OptionsScreen(model: GameModel) {
    model.version
    val s = model.profile.settings
    var asking by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Options", model::home)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            fun set(new: Settings) = model.change(new)
            Option("Sound", "Every button plays its own note.", s.sound) { set(s.copy(sound = it)) }
            Option("Vibration", "On mistakes and when a bug gets through.", s.haptics) { set(s.copy(haptics = it)) }
            Option("Mistakes jam the lamp", "Clear it with backspace, as in real typing. From level ${Curriculum.backspaceLevel} on.", s.jam) { set(s.copy(jam = it)) }
            Option("Fade the diagram", "Show it later and later as you get to know a key. Off shows it always.", s.fadeHints) { set(s.copy(fadeHints = it)) }
            Spacer(Modifier.height(20.dp))
            SideButton("Erase all progress", Modifier.fillMaxWidth()) { asking = true }
        }
    }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false }, containerColor = Night.panel,
        title = { Text("Erase all progress?", style = Type.heading) },
        text = { Text("This clears your field guide, scores and what the game knows about your keys.") },
        confirmButton = { TextButton({ asking = false; model.reset() }) { Text("Erase", style = Type.strong, color = Night.ember) } },
        dismissButton = { TextButton({ asking = false }) { Text("Keep", style = Type.strong, color = Night.lamp) } },
    )
}

@Composable
private fun Option(title: String, about: String, on: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f).padding(end = 12.dp)) {
        Text(title, style = Type.strong)
        Text(about, style = Type.small, color = Night.dim)
    }
    Switch(on, null, colors = SwitchDefaults.colors(checkedThumbColor = Night.sky, checkedTrackColor = Night.lamp, uncheckedTrackColor = Night.raised, uncheckedBorderColor = Night.line, uncheckedThumbColor = Night.dim))
}
