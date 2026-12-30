package dev.chordswarm.core

/** How well a key is known. Hints come later at each stage, so recall takes over from copying the diagram. */
enum class Stage(val hintDelayMs: Long, val label: String) {
    NEW(0, "new"), LEARNING(1500, "learning"), KNOWN(3500, "known"), FLUENT(6000, "fluent")
}

data class KeyStat(
    val correct: Int = 0,
    val errors: Int = 0,
    /** Smoothed time to find the key. */
    val timeMs: Double = UNSEEN_MS,
    val stage: Stage = Stage.NEW,
    /** Correct presses in a row that count toward the next stage. */
    val streak: Int = 0,
    val missesInRow: Int = 0,
) {
    val accuracy get() = if (correct + errors == 0) 0.0 else correct.toDouble() / (correct + errors)

    fun hit(ms: Long?, hinted: Boolean): KeyStat {
        // The first few measurements count fully, so one slow start does not linger.
        val weight = maxOf(0.2, 1.0 / (correct + 1))
        val time = if (ms == null) timeMs else timeMs + weight * (ms.coerceIn(80, MAX_MS) - timeMs)
        val earned = if (stage == Stage.NEW || !hinted) streak + 1 else streak
        val next = copy(correct = correct + 1, timeMs = time, streak = earned, missesInRow = 0)
        val up = when (stage) {
            Stage.NEW -> earned >= 4
            Stage.LEARNING -> earned >= 5
            Stage.KNOWN -> earned >= 8 && time < FLUENT_MS
            Stage.FLUENT -> false
        }
        return if (up) next.copy(stage = Stage.entries[stage.ordinal + 1], streak = 0) else next
    }

    fun miss(): KeyStat {
        val demote = missesInRow + 1 >= 2 && stage != Stage.NEW
        return copy(
            errors = errors + 1, streak = 0, missesInRow = if (demote) 0 else missesInRow + 1,
            stage = if (demote) Stage.entries[stage.ordinal - 1] else stage,
        )
    }

    companion object {
        const val UNSEEN_MS = 2800.0
        const val MAX_MS = 8000L
        const val FLUENT_MS = 900.0
    }
}

class Mastery(val stats: MutableMap<String, KeyStat> = mutableMapOf()) {
    operator fun get(id: String) = stats[id] ?: KeyStat()
    fun hit(id: String, ms: Long?, hinted: Boolean) { stats[id] = this[id].hit(ms, hinted) }
    fun miss(id: String) { stats[id] = this[id].miss() }

    fun predictedMs(id: String) = this[id].timeMs

    /** 0 for a key that is quick and reliable, about 3 for one that is new or often wrong. */
    fun need(id: String): Double {
        val s = this[id]
        if (s.correct + s.errors == 0) return 2.0
        val slow = ((s.timeMs - 500) / 2000).coerceIn(0.0, 1.0)
        val wrong = (s.errors.toDouble() / (s.correct + s.errors) * 4).coerceIn(0.0, 1.0)
        return slow + wrong + (Stage.FLUENT.ordinal - s.stage.ordinal) / 3.0
    }

    fun weakest(among: Collection<String>, n: Int) =
        among.filter { this[it].correct + this[it].errors > 0 }.sortedByDescending(::need).take(n)
}
