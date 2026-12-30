package dev.chordswarm

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.chordswarm.core.Chapter
import dev.chordswarm.core.Chord
import dev.chordswarm.core.Coach
import dev.chordswarm.core.Curriculum
import dev.chordswarm.core.Engine
import dev.chordswarm.core.Fx
import dev.chordswarm.core.Hint
import dev.chordswarm.core.Keys
import dev.chordswarm.core.Layout
import dev.chordswarm.core.Lesson
import dev.chordswarm.core.Level
import dev.chordswarm.core.Outcome
import dev.chordswarm.core.Profile
import dev.chordswarm.core.Settings
import dev.chordswarm.core.Stage
import dev.chordswarm.core.Target
import dev.chordswarm.ui.Sparks
import java.time.LocalDate

sealed interface Screen {
    data object Home : Screen
    data object Chart : Screen
    data object Options : Screen
    data class Learn(val level: Level, val lesson: Lesson) : Screen
    /** [level] is null for endless play. */
    data class Play(val level: Level?, val engine: Engine) : Screen
    data class Result(val level: Level?, val engine: Engine, val outcome: Outcome) : Screen
}

class GameModel(app: Application) : AndroidViewModel(app) {
    private val store = app.getSharedPreferences("profile", Context.MODE_PRIVATE)
    val profile = Profile.decode(store.getString("v1", "") ?: "")
    val sound = Sound(app) { profile.settings }

    var screen by mutableStateOf<Screen>(Screen.Home)
        private set

    /** The connected keyboard's name, or null. */
    var keyboard by mutableStateOf<String?>(null)
        private set

    /** Bumped whenever the lesson or the profile changes, since those are plain objects. */
    var version by mutableIntStateOf(0)
        private set

    // Playing
    val sparks = Sparks()
    var frame by mutableLongStateOf(0)
        private set
    var paused by mutableStateOf(false)
        private set
    var hint by mutableStateOf<Hint?>(null)
        private set
    var jammed by mutableStateOf(false)
        private set
    var advice by mutableStateOf<String?>(null)
        private set
    var banner by mutableStateOf<Fx.Banner?>(null)
        private set
    private var bannerMs = 0f
    private var adviceMs = 0f
    private var adviceFor: String? = null
    private var slowMs = 0f
    private var shownAt = 0L

    /** The last key looked at on the chart. */
    var charted by mutableStateOf<Target?>(Layout.target('e'))
        private set

    val today: Long get() = LocalDate.now().toEpochDay()

    private fun save() = store.edit().putString("v1", profile.encode()).apply()

    private fun show(s: Screen) {
        screen = s
        shownAt = SystemClock.uptimeMillis()
    }

    fun home() {
        val s = screen
        if (s is Screen.Learn) save()
        show(Screen.Home)
        version++
    }
    fun chart() = show(Screen.Chart)
    fun options() = show(Screen.Options)

    fun change(settings: Settings) {
        profile.settings = settings
        save()
        version++
    }

    fun start(level: Level) = show(Screen.Learn(level, Lesson(level.targets, profile.mastery)))

    fun play(level: Level?) {
        val script = if (level == null) profile.endlessScript() else profile.script(level)
        val engine = Engine(script, profile.mastery, profile.rules(level))
        sparks.clear()
        paused = false
        advice = null
        banner = null
        hint = null
        jammed = false
        slowMs = 0f
        show(Screen.Play(level, engine))
    }

    fun pause() { if (screen is Screen.Play) paused = true }
    fun resume() { paused = false }

    fun keyboardChanged(name: String?) {
        // The Twiddler drops its connection when it goes to sleep; do not let the swarm use that.
        if (name == null && keyboard != null) pause()
        keyboard = name
    }

    // ---- time

    fun tick(dt: Float) {
        when (val s = screen) {
            is Screen.Learn -> if (s.lesson.part == Lesson.Part.MIX) {
                val before = s.lesson.hintVisible
                s.lesson.waitedMs += dt
                if (s.lesson.hintVisible != before) version++
            }
            is Screen.Play -> if (!paused) {
                slowMs -= dt
                // A short slow-down after a mistake leaves time to read what went wrong.
                s.engine.update(if (slowMs > 0) dt * 0.35f else dt)
                sparks.update(dt)
                handle(s)
                hint = s.engine.hint
                jammed = s.engine.jammed
                if (banner != null) { bannerMs -= dt; if (bannerMs <= 0) banner = null }
                if (advice != null) { adviceMs -= dt; if (adviceMs <= 0) advice = null }
                frame++
            }
            else -> Unit
        }
    }

    private fun handle(s: Screen.Play) {
        for (fx in s.engine.drain()) when (fx) {
            is Fx.Hit -> {
                sound.chord(fx.target.chord)
                sparks.zap(fx.enemy, fx.target.chord)
                if (fx.target.text == adviceFor) advice = null
            }
            is Fx.Kill -> {
                sound.play("kill", 0.35f)
                sparks.caught(fx.enemy, fx.points, fx.asChord)
                if (fx.enemy.kind == dev.chordswarm.core.Kind.CHORD && !fx.asChord) advise("Right letters. Pressed as one chord it pays twelve times as much.", null)
            }
            is Fx.PhraseDone -> { sound.play("combo"); sparks.caught(fx.enemy, 100, false) }
            is Fx.Miss -> {
                sound.play("miss", 0.6f)
                sound.buzz(40, 160)
                sparks.shake(1f)
                if (profile.mastery[fx.expected.text].stage <= Stage.LEARNING) slowMs = 1400f
                advise(Coach.diagnose(fx.expected, fx.actual), fx.expected.text)
            }
            Fx.StillJammed -> { sound.play("miss", 0.35f); sparks.shake(0.5f) }
            Fx.Unjam -> sound.play("free", 0.4f)
            is Fx.Burn -> { sound.play("burn", 0.8f); sound.buzz(120, 255); sparks.burn(fx.enemy); sparks.shake(2f) }
            is Fx.Banner -> { banner = fx; bannerMs = 1600f; sound.play(if (s.level != null && s.engine.waveNumber == 4) "boss" else "wave", 0.5f) }
            is Fx.Combo -> { sound.play("combo", 0.4f); sparks.combo(fx.multiplier) }
            Fx.Won, Fx.Lost -> {
                val outcome = profile.finish(s.level, s.engine, today)
                save()
                sound.play(if (s.engine.won) "won" else "lost", 0.6f)
                show(Screen.Result(s.level, s.engine, outcome))
                return
            }
        }
    }

    private fun advise(text: String, forKey: String?) {
        advice = text
        adviceFor = forKey
        adviceMs = 7000f
    }

    // ---- keys

    /** A chord pressed on the screen. */
    fun press(chord: Chord) {
        val s = screen
        val wordsOn = when (s) {
            is Screen.Learn -> s.level.chapter == Chapter.WORDS
            is Screen.Play -> s.engine.script.run { newChords.isNotEmpty() || knownChords.isNotEmpty() }
            else -> true
        }
        val out = Layout.output(chord)?.takeIf { it.length == 1 || wordsOn }
        val at = SystemClock.uptimeMillis()
        if (out == null) {
            sound.play("miss", 0.4f)
            if (s is Screen.Play) advise("Nothing is on that chord.", null)
        } else if (s is Screen.Chart) {
            chartShow(Layout.target(out))
        } else {
            out.forEachIndexed { i, c -> key(c, at + i * 10) }
        }
    }

    fun chartShow(t: Target) {
        charted = t
        sound.chord(t.chord)
    }

    /** Returns true if the key was used. */
    fun key(c: Char, at: Long): Boolean {
        // Fast typists run on past the end of a game; do not let that skip the results.
        val settled = SystemClock.uptimeMillis() - shownAt > if (screen is Screen.Home) 300 else 1200
        val go = c == ' ' || c == Keys.ENTER
        when (val s = screen) {
            // Enter and the arrows stay with whatever is focused, so the menu works without touching the screen.
            is Screen.Home -> if (c == ' ') { if (settled) start(profile.nextLevel) } else return false
            is Screen.Learn -> learn(s, c, at)
            is Screen.Play -> when {
                paused -> if (go) resume()
                !s.engine.over -> { s.engine.type(c, at); handle(s) }
            }
            is Screen.Result -> if (settled) when {
                go -> next(s)
                c == Keys.BACKSPACE -> play(s.level)
            }
            is Screen.Chart -> if (Layout.chord(c) != null) chartShow(Layout.target(c))
            is Screen.Options -> return false
        }
        return true
    }

    private fun learn(s: Screen.Learn, c: Char, at: Long) {
        val wanted = s.lesson.current ?: return
        when (s.lesson.type(c, at)) {
            true -> sound.chord(wanted.chord)
            false -> { sound.play("miss", 0.5f); sound.buzz(40, 160) }
            null -> Unit
        }
        version++
        if (s.lesson.part == Lesson.Part.DONE) {
            save()
            play(s.level)
        }
    }

    fun next(s: Screen.Result) {
        val level = s.level
        when {
            level == null || !s.engine.won -> play(level)
            level.id < Curriculum.levels.size -> start(Curriculum.level(level.id + 1))
            else -> home()
        }
    }

    fun reset() {
        store.edit().clear().apply()
        profile.results.clear(); profile.mastery.stats.clear(); profile.days.clear()
        profile.ease = 1.0; profile.bestWpm = 0.0; profile.bestEndless = 0; profile.bestEndlessWave = 0; profile.presses = 0
        save()
        version++
    }

    override fun onCleared() = sound.release()
}
