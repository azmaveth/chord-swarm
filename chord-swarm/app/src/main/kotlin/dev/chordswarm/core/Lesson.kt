package dev.chordswarm.core

import kotlin.random.Random

/**
 * Meets new keys one at a time, then mixes them. In the mix the diagram waits a moment, because trying to remember a
 * chord before seeing it is what makes it stick.
 */
class Lesson(val targets: List<Target>, private val mastery: Mastery, private val random: Random = Random.Default) {
    enum class Part { MEET, MIX, DONE }

    var part = Part.MEET
        private set
    private var index = 0
    private val mix = ArrayDeque<Target>()

    /** Correct presses of the current target while meeting it. */
    var reps = 0
        private set
    var mixTotal = 0
        private set
    val mixDone get() = mixTotal - mix.size
    var message: String? = null
        private set
    val meetNumber get() = index + 1

    val current: Target? get() = when (part) {
        Part.MEET -> targets[index]
        Part.MIX -> mix.first()
        Part.DONE -> null
    }

    /** Set by the screen as time passes; decides whether the diagram shows during the mix. */
    var waitedMs = 0f
    private var missed = false
    val hintVisible get() = part == Part.MEET || missed || waitedMs >= MIX_HINT_MS

    private var partial = ""
    private var lastAt = Long.MIN_VALUE / 2
    private var lastMissAt = Long.MIN_VALUE / 2

    /** True for a hit, false for a miss, null when there is nothing to judge yet. */
    fun type(c: Char, at: Long): Boolean? {
        val want = current ?: return null
        if (at - lastMissAt < Engine.BURST_MS) {
            lastMissAt = at
            return null
        }
        if (want.isWord) {
            if (at - lastAt >= Engine.BURST_MS) {
                // Typing the word letter by letter: right letters, wrong way.
                if (partial.isNotEmpty() && want.text.startsWith(partial + c)) {
                    partial += c
                    lastAt = at
                    message = "Right letters. Now press them all at once, then let go."
                    if (partial == want.text) partial = ""
                    return null
                }
                partial = ""
            }
            if (!want.text.startsWith(partial + c)) return miss(want, c, at)
            val burst = partial.isEmpty() || at - lastAt < Engine.BURST_MS
            partial += c
            lastAt = at
            if (partial != want.text || !burst) return null
            partial = ""
            return hit(want)
        }
        return if (c == want.text[0]) hit(want) else miss(want, c, at)
    }

    private fun hit(t: Target): Boolean {
        mastery.hit(t.text, waitedMs.toLong().takeIf { part == Part.MIX && it in 1..KeyStat.MAX_MS }, hintVisible)
        message = null
        when (part) {
            Part.MEET -> if (++reps >= REPS) {
                reps = 0
                if (++index >= targets.size) startMix()
            }
            Part.MIX -> {
                mix.removeFirst()
                if (mix.isEmpty()) part = Part.DONE
            }
            Part.DONE -> Unit
        }
        waitedMs = 0f
        missed = false
        return true
    }

    private fun miss(t: Target, c: Char, at: Long): Boolean {
        partial = ""
        lastMissAt = at
        message = Coach.diagnose(t, c)
        if (part == Part.MIX) {
            mastery.miss(t.text)
            // Ask again shortly, once, while the correction is fresh.
            if (!missed) {
                mix.add(minOf(3, mix.size), t)
                mixTotal++
            }
        }
        missed = true
        return false
    }

    private fun startMix() {
        // With a single new key there is nothing to mix.
        if (targets.size < 2) {
            part = Part.DONE
            return
        }
        index = targets.size - 1
        part = Part.MIX
        repeat(3) {
            var round = targets.shuffled(random)
            if (mix.isNotEmpty() && round.first() == mix.last()) round = round.reversed()
            mix.addAll(round)
        }
        mixTotal = mix.size
    }

    companion object {
        const val REPS = 3
        const val MIX_HINT_MS = 1300f
    }
}
