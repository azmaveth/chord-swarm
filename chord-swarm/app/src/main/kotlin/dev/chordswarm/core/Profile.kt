package dev.chordswarm.core

data class LevelResult(val stars: Int, val score: Int)

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    /** Wrong keys jam the lamp until backspace is pressed. */
    val jam: Boolean = true,
    val fadeHints: Boolean = true,
)

data class Outcome(val stars: Int, val newBest: Boolean, val firstCatch: Boolean)

/** Everything worth keeping between games, with a plain text form for storage. */
class Profile {
    val mastery = Mastery()
    val results = mutableMapOf<Int, LevelResult>()
    var settings = Settings()
    var ease = 1.0
    var bestWpm = 0.0
    var bestEndless = 0
    var bestEndlessWave = 0
    var presses = 0

    /** Days played, as days since 1970. */
    val days = sortedSetOf<Long>()

    val nextLevel: Level get() = Curriculum.levels.firstOrNull { it.id !in results } ?: Curriculum.levels.last()
    val finished get() = Curriculum.levels.all { it.id in results }

    /** Days in a row up to today. A streak still counts if today's practice has not happened yet. */
    fun streak(today: Long): Int {
        var day = if (today in days) today else today - 1
        var n = 0
        while (day in days) { n++; day-- }
        return n
    }

    fun rules(level: Level?) = Rules(
        jam = settings.jam && (level?.id ?: Curriculum.backspaceLevel) >= Curriculum.backspaceLevel && (level != null || Curriculum.backspaceLevel in results),
        fadeHints = settings.fadeHints, ease = ease, shield = if (level == null) 3 else 5,
    )

    fun script(level: Level): Script {
        val available = Curriculum.available(level)
        return Script(
            title = level.title, focus = level.keys.toSet(), available = available,
            newChords = level.chords, knownChords = Curriculum.knownChords(level) - level.chords.toSet(),
            snippets = level.snippets, bosses = level.bosses, bug = level.bug,
        )
    }

    /** The furthest level cleared, or the first one before anything is. */
    private val reached: Level get() = Curriculum.levels.lastOrNull { it.id in results && it.chapter != Chapter.WORDS } ?: Curriculum.levels.first()

    /** Endless play with every key learned so far, leaning on the weak ones. */
    fun endlessScript(): Script {
        val cleared = Curriculum.levels.filter { it.id in results }.ifEmpty { listOf(reached) }
        val available = Curriculum.available(reached)
        return Script(
            title = "Night shift", focus = mastery.weakest(available.map { it.toString() }, 5).map { it[0] }.toSet(), available = available,
            knownChords = cleared.flatMap { it.chords }, snippets = cleared.flatMap { it.snippets }.filter { s -> s.all { it in available } },
            bosses = cleared.flatMap { it.bosses }.filter { s -> s.all { it in available } }, endless = true,
        )
    }

    /** Folds a finished game into the profile. */
    fun finish(level: Level?, engine: Engine, today: Long): Outcome {
        presses += engine.hits + engine.misses
        days += today
        if (engine.hits >= 40) bestWpm = maxOf(bestWpm, engine.wpm)
        if (level == null) {
            val best = engine.score > bestEndless
            if (best) {
                bestEndless = engine.score
                bestEndlessWave = engine.waveNumber
            }
            return Outcome(0, best, false)
        }
        if (!engine.won) {
            ease = (ease * 1.2).coerceAtMost(2.0)
            return Outcome(0, newBest = false, firstCatch = false)
        }
        val stars = when {
            engine.accuracy >= 0.95 && engine.shield >= 4 -> 3
            engine.accuracy >= 0.88 -> 2
            else -> 1
        }
        if (stars == 3) ease = (ease * 0.94).coerceAtLeast(0.75)
        val old = results[level.id]
        results[level.id] = LevelResult(maxOf(stars, old?.stars ?: 0), maxOf(engine.score, old?.score ?: 0))
        return Outcome(stars, engine.score > (old?.score ?: 0), old == null)
    }

    fun encode(): String = buildString {
        appendLine("v 1")
        appendLine("play $ease $bestWpm $bestEndless $bestEndlessWave $presses")
        with(settings) { appendLine("set $sound $haptics $jam $fadeHints") }
        appendLine("days ${days.joinToString(" ")}".trim())
        for ((id, r) in results) appendLine("level $id ${r.stars} ${r.score}")
        for ((id, k) in mastery.stats) {
            // Keys such as space and enter would break a line-based file, so ids are written as code points.
            val code = id.map { it.code.toString(16) }.joinToString("-")
            appendLine("key $code ${k.correct} ${k.errors} ${k.timeMs} ${k.stage} ${k.streak} ${k.missesInRow}")
        }
    }

    companion object {
        /** Unreadable lines are skipped: losing one key's history beats losing all of it. */
        fun decode(text: String): Profile = Profile().apply {
            for (line in text.lines()) try {
                val f = line.split(" ")
                when (f[0]) {
                    "play" -> {
                        ease = f[1].toDouble(); bestWpm = f[2].toDouble(); bestEndless = f[3].toInt()
                        bestEndlessWave = f[4].toInt(); presses = f[5].toInt()
                    }
                    "set" -> settings = Settings(f[1].toBooleanStrict(), f[2].toBooleanStrict(), f[3].toBooleanStrict(), f[4].toBooleanStrict())
                    "days" -> f.drop(1).mapTo(days) { it.toLong() }
                    "level" -> results[f[1].toInt()] = LevelResult(f[2].toInt(), f[3].toInt())
                    "key" -> mastery.stats[f[1].split("-").joinToString("") { it.toInt(16).toChar().toString() }] =
                        KeyStat(f[2].toInt(), f[3].toInt(), f[4].toDouble(), Stage.valueOf(f[5]), f[6].toInt(), f[7].toInt())
                }
            } catch (_: IllegalArgumentException) {
            } catch (_: IndexOutOfBoundsException) {
            }
        }
    }
}
