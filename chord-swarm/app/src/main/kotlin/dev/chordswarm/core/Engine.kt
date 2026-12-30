package dev.chordswarm.core

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class Kind { SOLO, WORD, CHORD, BOSS }

/** One bug on the field. [x] and [y] run from 0 to 1; the lamp is at y = 1. */
class Enemy(val id: Int, text: String, val kind: Kind, val x: Float, val fallMs: Float, val seed: Int) {
    var text = text
        internal set
    var y = 0f
        internal set
    var typed = 0
        internal set
    var ageMs = 0f
        internal set
    internal var firstHitAt = 0L

    /** Bosses have several phrases to get through. */
    var phrasesLeft: List<String> = emptyList()
        internal set
    var phrasesTotal = 1
        internal set
    val next: Char get() = text[typed]

    /** Bugs drift sideways a little, which makes them look alive without making them harder to read. */
    val drawX get() = if (kind == Kind.BOSS) x else x + 0.018f * sin(ageMs / 900f + seed)
}

/** Things that just happened, for the screen and the speaker. */
sealed interface Fx {
    data class Hit(val enemy: Enemy, val target: Target) : Fx
    data class Kill(val enemy: Enemy, val points: Int, val asChord: Boolean) : Fx
    data class Miss(val expected: Target, val actual: Char?, val enemy: Enemy?) : Fx
    data object StillJammed : Fx
    data object Unjam : Fx
    data class Burn(val enemy: Enemy) : Fx
    data class Banner(val title: String, val subtitle: String) : Fx
    data class PhraseDone(val enemy: Enemy) : Fx
    data class Combo(val multiplier: Int) : Fx
    data object Won : Fx
    data object Lost : Fx
}

/** What the player should press next, and whether to show it. */
data class Hint(val target: Target, val enemy: Enemy?, val visible: Boolean, val stage: Stage)

data class Rules(
    val jam: Boolean,
    val fadeHints: Boolean = true,
    /** Above 1 gives more time. Moves with how the last games went. */
    val ease: Double = 1.0,
    val shield: Int = 5,
)

/** What a game is made of. */
class Script(
    val title: String,
    /** Keys that come up most. */
    val focus: Set<Char>,
    val available: Set<Char>,
    /** Word chords being taught now, and those already known. */
    val newChords: List<String> = emptyList(),
    val knownChords: List<String> = emptyList(),
    val snippets: List<String> = emptyList(),
    val bosses: List<String> = emptyList(),
    val bug: Bug? = null,
    val endless: Boolean = false,
)

data class Wave(val title: String, val subtitle: String, val items: List<Item>, val slack: Double, val density: Double) {
    data class Item(val text: String, val kind: Kind)
}

/**
 * The game itself, free of Android so it can be tested by playing it.
 *
 * Pacing: every bug gets as long to land as this player needs to clear it and everything ahead of it, times a slack
 * factor. The need is predicted from the player's own time per key, so four words a minute and forty are both playable.
 */
class Engine(val script: Script, val mastery: Mastery, val rules: Rules, private val random: Random = Random.Default) {
    val enemies = mutableListOf<Enemy>()
    var target: Enemy? = null
        private set
    var shield = rules.shield
        private set
    var score = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    var hits = 0
        private set
    var misses = 0
        private set
    var jammed = false
        private set
    var waveNumber = 0
        private set
    var over = false
        private set
    var won = false
        private set
    private var clock = 0.0
    private val clockMs get() = clock.toLong()

    /** Time with something to type, for words per minute. */
    var activeMs = 0f
        private set
    val waveCount get() = if (script.endless) null else 4
    val multiplier get() = min(5, 1 + combo / 10)
    val accuracy get() = if (hits + misses == 0) 1.0 else hits.toDouble() / (hits + misses)
    val wpm get() = if (activeMs < 1000) 0.0 else hits / 5.0 / (activeMs / 60_000.0)

    /** Mix-ups in this game: expected to typed, with counts. */
    val confusions = mutableMapOf<Pair<Char, Char>, Int>()
    val missedKeys = mutableMapOf<String, Int>()

    private val fx = mutableListOf<Fx>()
    private var wave: Wave? = null
    private val queue = ArrayDeque<Wave.Item>()
    private var pauseMs = 0f
    private var sinceSpawn = 0f
    private var nextId = 1
    private val recent = ArrayDeque<String>()
    private val pool = (WordBank.words + script.snippets).filter { w -> w.all { it in script.available } }
    private val lanes = floatArrayOf(0.2f, 0.5f, 0.8f, 0.35f, 0.65f)
    private var lane = random.nextInt(lanes.size)
    private var focusKey: Pair<Int, Int>? = null
    private var focusSince = 0L
    private var focusMissed = false
    private var lastHitAt = Long.MIN_VALUE / 2
    private var lastMissAt = Long.MIN_VALUE / 2

    fun drain(): List<Fx> = fx.toList().also { fx.clear() }

    // ---- time

    fun update(dt: Float) {
        if (over) return
        clock += dt
        if (pauseMs > 0) {
            pauseMs -= dt
            return
        }
        if (queue.isEmpty() && enemies.isEmpty()) {
            nextWave()
            return
        }
        sinceSpawn += dt
        spawnIfDue()
        if (enemies.isNotEmpty()) activeMs += dt
        for (e in enemies.toList()) {
            e.ageMs += dt
            e.y += dt / e.fallMs * if (e.kind == Kind.BOSS) 1f + 0.35f * sin(e.ageMs / 1400f * PI.toFloat()) else 1f
            if (e.y >= 1f) land(e)
            if (over) return
        }
        refocus()
    }

    private fun nextWave() {
        if (!script.endless && waveNumber == 4) {
            over = true
            won = true
            fx += Fx.Won
            return
        }
        waveNumber++
        val w = if (script.endless) endlessWave(waveNumber) else levelWave(waveNumber)
        wave = w
        queue.addAll(w.items)
        sinceSpawn = 10_000f
        pauseMs = 1600f
        fx += Fx.Banner(w.title, w.subtitle)
    }

    private fun land(e: Enemy) {
        fx += Fx.Burn(e)
        combo = 0
        if (e.typed < e.text.length) mastery.miss(unit(e).text)
        if (e.kind == Kind.BOSS) {
            shield -= 2
            e.y = 0.3f
        } else {
            shield -= 1
            enemies.remove(e)
            if (target === e) target = null
        }
        if (shield <= 0) {
            shield = 0
            over = true
            fx += Fx.Lost
        }
    }

    // ---- what comes next

    private val averageMs get() = script.focus.ifEmpty { script.available }.map { mastery.predictedMs(it.toString()) }.average()

    private val slow get() = averageMs > 1800

    /** Keys to type in a word wave, sized by time so that a level is one short sitting at any speed. */
    private fun keyBudget(seconds: Int) = (seconds * 1000 / averageMs).toInt().coerceIn(15, 90)

    private fun levelWave(n: Int): Wave = when (n) {
        1 -> Wave("Scouts", if (script.newChords.isEmpty()) "One key each" else "One chord each", solos((if (slow) 8 else 12) + (script.focus.size + script.newChords.size).coerceAtMost(if (slow) 4 else 6)), 2.1, 3.2)
        2 -> Wave("Swarm", "Whole words now", words(keyBudget(45)), 1.8, 2.1)
        3 -> Wave("Night flight", "Everything at once", (words(keyBudget(35)) + solos(5)).shuffled(random), 1.55, 2.9)
        else -> Wave(script.bug?.name ?: "Boss", script.bug?.latin ?: "", listOf(boss(if (slow) 1 else 2)), 1.75, 1.0)
    }

    private fun endlessWave(n: Int): Wave {
        val slack = max(1.1, 2.6 - 0.12 * n)
        return if (n % 4 == 0) Wave("Wave $n", "A big one", listOf(boss(min(3, 1 + n / 8))), slack + 0.2, 1.0)
        else Wave("Wave $n", "", (words(20 + 5 * n) + solos(3)).shuffled(random), slack, 2.0 + 0.15 * n)
    }

    private fun boss(phrases: Int): Wave.Item {
        val all = script.bosses.ifEmpty { listOf("the end") }
        val own = if (slow) all.sortedBy { it.length }.take(2) else all
        return Wave.Item(own.shuffled(random).take(phrases).joinToString(SEPARATOR), Kind.BOSS)
    }

    private fun solos(n: Int): List<Wave.Item> {
        val focus = script.focus.map { it.toString() } + script.newChords
        val others = (script.available.map { it.toString() } + script.knownChords).filter { it !in focus }
        // Each new key comes up at least twice; the rest leans on whatever is weakest.
        val sure = focus.flatMap { listOf(it, it) }.shuffled(random).take(n)
        val rest = List(n - sure.size) {
            if (others.isEmpty() || random.nextFloat() < 0.55f) pick(focus.ifEmpty { others }) { 0.3 + mastery.need(it) }
            else pick(others) { 0.1 + mastery.need(it) }
        }
        val all = (sure + rest).shuffled(random).toMutableList()
        for (i in 1 until all.size) if (all[i] == all[i - 1]) {
            val j = all.indices.firstOrNull { it != i && all[it] != all[i] && all.getOrNull(it - 1) != all[i] && all.getOrNull(it + 1) != all[i] }
            if (j != null) all[i] = all[j].also { _ -> all[j] = all[i] }
        }
        return all.map { Wave.Item(it, if (it.length > 1) Kind.CHORD else Kind.SOLO) }
    }

    private fun words(keys: Int): List<Wave.Item> {
        val limit = if (averageMs > 2000) 5 else if (averageMs > 1100) 7 else 12
        val fits = pool.filter { it.length in 2..limit }.ifEmpty { pool }
        // Symbols are rare in a big word list, so most picks come from the texts that use what this level teaches.
        val taught = fits.filter { w -> w.any { it in script.focus } || script.newChords.any { it in w } }
        val out = mutableListOf<Wave.Item>()
        var left = keys
        while (left > 0) {
            val from = if (taught.size >= 4 && out.size % 5 != 3) taught else fits
            val fresh = from.filter { it !in recent }.ifEmpty { from }
            var text = pick(fresh, ::weight)
            recent.addLast(text)
            if (recent.size > min(14, from.size * 2 / 3)) recent.removeFirst()
            if (Keys.BACKSPACE in script.focus && random.nextFloat() < 0.6f) text = withTypo(text)
            out += Wave.Item(text, Kind.WORD)
            left -= text.length
        }
        return out
    }

    private fun weight(w: String): Double {
        val focus = w.count { it in script.focus }
        val chords = script.newChords.count { it in w }
        val need = w.sumOf { mastery.need(it.toString()) } / w.length
        return (0.15 + focus.coerceAtMost(3) + 2.5 * chords) * (0.4 + need) * if (w in script.snippets) 2.0 else 1.0
    }

    /** "rest" becomes "ra⌫est": the mistake is part of the word, so backspace gets typed where it is really needed. */
    private fun withTypo(w: String): String {
        val at = random.nextInt(1, w.length)
        val wrong = script.available.filter { it in 'a'..'z' && it != w[at] }.random(random)
        return w.substring(0, at) + wrong + Keys.BACKSPACE + w.substring(at)
    }

    private inline fun <T> pick(from: List<T>, weight: (T) -> Double): T {
        val weights = from.map(weight)
        var r = random.nextDouble() * weights.sum()
        for (i in from.indices) {
            r -= weights[i]
            if (r < 0) return from[i]
        }
        return from.last()
    }

    // ---- spawning

    private fun work(text: String, from: Int = 0) = (from until text.length).sumOf { mastery.predictedMs(text[it].toString()) }
    private fun work(item: Wave.Item) = if (item.kind == Kind.CHORD) mastery.predictedMs(item.text) else work(item.text)
    private fun work(e: Enemy) = if (e.kind == Kind.CHORD) mastery.predictedMs(e.text) else work(e.text, e.typed)

    private fun spawnIfDue() {
        val w = wave ?: return
        if (queue.isEmpty() || enemies.size >= MAX_LIVE || sinceSpawn < 500) return
        // Prefer a bug whose first key is not already on the field, so the first press says which one you mean.
        val taken = enemies.map { it.text[0] }.toSet()
        val index = queue.indices.take(5).firstOrNull { queue[it].text[0] !in taken } ?: 0
        val item = queue[index]
        val pending = enemies.sumOf(::work)
        if (enemies.isNotEmpty() && pending > work(item) * (w.density - 1)) return
        queue.removeAt(index)

        val struggling = if (shield <= 2) 1.2 else 1.0
        val phrases = if (item.kind == Kind.BOSS) item.text.split(SEPARATOR) else listOf(item.text)
        val need = if (item.kind == Kind.BOSS) work(phrases[0]) else work(item)
        val fall = max(MIN_FALL, 1500 + (pending + need) * w.slack * rules.ease * struggling)
        lane = (lane + 1) % lanes.size
        val half = min(0.42f, phrases[0].length * 0.021f + 0.03f)
        val x = if (item.kind == Kind.BOSS) 0.5f else lanes[lane].coerceIn(half, 1 - half)
        enemies += Enemy(nextId++, phrases[0], item.kind, x, fall.toFloat(), random.nextInt(1000)).also {
            it.phrasesLeft = phrases.drop(1)
            it.phrasesTotal = phrases.size
        }
        sinceSpawn = 0f
    }

    // ---- typing

    /** The bug to deal with now: the one being typed, otherwise the one closest to the lamp. */
    val focus: Enemy? get() = target ?: enemies.maxByOrNull { it.y }

    /** The next press for [e]: a word chord if one fits here, otherwise a key. */
    private fun unit(e: Enemy): Target {
        if (e.kind == Kind.CHORD) return Layout.word(e.text)
        val chord = (script.newChords + script.knownChords).filter { e.text.startsWith(it, e.typed) }.maxByOrNull { it.length }
        return if (chord != null) Layout.word(chord) else Layout.target(e.next)
    }

    val hint: Hint?
        get() {
            val e = focus ?: return null
            if (jammed) return Hint(Layout.target(Keys.BACKSPACE), e, true, mastery[Keys.BACKSPACE.toString()].stage)
            val t = unit(e)
            val stage = mastery[t.text].stage
            return Hint(t, e, !rules.fadeHints || focusMissed || clockMs - focusSince >= stage.hintDelayMs, stage)
        }

    private fun refocus() {
        val e = focus
        val key = e?.let { it.id to (if (it.kind == Kind.CHORD) 0 else it.typed) + 1000 * it.phrasesLeft.size }
        if (key != focusKey) {
            focusKey = key
            focusSince = clockMs
            focusMissed = false
        }
    }

    /** [at] is the time of the key event in ms. Only differences between key events matter. */
    fun type(c: Char, at: Long) {
        if (over) return
        // The tail of a word chord that already counted as one mistake.
        if (at - lastMissAt < BURST_MS) {
            lastMissAt = at
            return
        }
        if (jammed) {
            if (c == Keys.BACKSPACE) {
                jammed = false
                mastery.hit(c.toString(), null, hinted = true)
                focusSince = clockMs
                fx += Fx.Unjam
            } else {
                lastMissAt = at
                fx += Fx.StillJammed
            }
            return
        }
        val e = target ?: enemies.filter { it.text[0] == c }.maxByOrNull { it.y }
        // Only part of a word chord went down the first time: let the second try start afresh.
        if (e != null && e.kind == Kind.CHORD && e.typed > 0 && c == e.text[0] && at - lastHitAt >= BURST_MS) e.typed = 0
        if (e == null || e.next != c) return miss(c, at)
        hit(e, c, at)
    }

    private fun miss(c: Char, at: Long) {
        val aimed = target ?: closest(c)
        // A stray space between words, or a backspace too many, is not worth punishing.
        if (aimed == null || c == Keys.BACKSPACE || (c == ' ' && target == null && ' ' !in script.focus)) return
        val expected = unit(aimed)
        misses++
        combo = 0
        lastMissAt = at
        focusMissed = true
        mastery.miss(expected.text)
        missedKeys.merge(expected.text, 1, Int::plus)
        if (!expected.isWord) confusions.merge(aimed.next to c, 1, Int::plus)
        if (aimed.kind == Kind.CHORD) aimed.typed = 0
        jammed = rules.jam
        fx += Fx.Miss(expected, c.takeIf { Layout.chord(it) != null }, aimed)
    }

    /** With no bug picked yet, assume the player meant the one whose first chord is most like what arrived. */
    private fun closest(c: Char): Enemy? {
        val got = Layout.chord(c) ?: return focus
        return enemies.sortedByDescending { it.y }.minByOrNull { (got.mask xor unit(it).chord.mask).countOneBits() }
    }

    private fun hit(e: Enemy, c: Char, at: Long) {
        refocus()
        val gap = at - lastHitAt
        val burst = gap < BURST_MS && e.typed > 0
        val shown = hint?.takeIf { it.enemy === e }?.visible ?: false
        val unit = unit(e)
        if (e.typed == 0) {
            target = e
            e.firstHitAt = at
        }
        if (e.kind != Kind.CHORD && !burst) mastery.hit(c.toString(), time(at), shown)
        hits++
        combo++
        if (combo > bestCombo) bestCombo = combo
        if (combo % 10 == 0 && combo <= 40) fx += Fx.Combo(multiplier)
        score += (if (shown) 10 else 15) * multiplier
        e.typed++
        lastHitAt = at
        fx += Fx.Hit(e, if (e.kind == Kind.CHORD) unit else Layout.target(c))
        if (e.typed == e.text.length) finish(e, at, shown)
        refocus()
    }

    /** How long this key took, or null if the player was not really looking for it. */
    private fun time(at: Long): Long? {
        val sinceHit = at - lastHitAt
        return min(sinceHit, clockMs - focusSince).takeIf { it in 1..KeyStat.MAX_MS }
    }

    private fun finish(e: Enemy, at: Long, shown: Boolean) {
        if (e.kind == Kind.BOSS && e.phrasesLeft.isNotEmpty()) {
            fx += Fx.PhraseDone(e)
            score += 100 * multiplier
            e.text = e.phrasesLeft.first()
            e.phrasesLeft = e.phrasesLeft.drop(1)
            e.typed = 0
            e.y = max(0f, e.y - 0.35f)
            return
        }
        val asChord = e.kind == Kind.CHORD && at - e.firstHitAt < BURST_MS * (e.text.length - 1)
        if (asChord) mastery.hit(e.text, (clockMs - focusSince).coerceAtMost(KeyStat.MAX_MS), shown)
        val points = when {
            e.kind == Kind.BOSS -> 500
            asChord -> 60 * e.text.length
            e.kind == Kind.CHORD -> 5 * e.text.length
            else -> 10 * e.text.length
        } * multiplier
        score += points
        enemies.remove(e)
        target = null
        fx += Fx.Kill(e, points, asChord)
    }

    companion object {
        /** Keys closer together than this came from one chord. Nobody presses two chords that fast. */
        const val BURST_MS = 110L
        private const val MIN_FALL = 4500.0
        private const val MAX_LIVE = 5
        private const val SEPARATOR = "\u0000"
    }
}
