package dev.chordswarm.core

/** Turns chords into words: how to press one, and what went wrong with the last one. */
object Coach {
    private fun String.cap() = replaceFirstChar { it.uppercase() }

    private fun place(b: Button) = when (b.column) {
        Column.CURL -> "curled in"
        Column.HOME -> "home"
        Column.REACH -> "reaching out"
        null -> b.name.lowercase().cap()
    }

    fun describe(target: Target): String {
        val chord = target.chord
        val thumb = chord.on(Finger.THUMB)
        val fingers = chord.buttons.filter { it.finger != Finger.THUMB }
        val main = when {
            fingers.size == 1 -> "${fingers[0].finger.label.cap()}, ${place(fingers[0])}."
            Button.M1 in chord && !target.isWord ->
                "Hold space, add " + fingers.drop(1).joinToString(" and ") { "${it.finger.label} ${place(it)}" } + "."
            else -> fingers.joinToString(", ") { "${it.finger.label.removeSuffix(" finger")} ${place(it)}" }.cap() + "."
        }
        return if (thumb == null) main else "Thumb on ${place(thumb)}. $main"
    }

    /** [actual] is what arrived instead, or null if it is not on the layout. */
    fun diagnose(expected: Target, actual: Char?): String {
        val got = actual?.let(Layout::chord) ?: return describe(expected)
        val want = expected.chord
        val hit = "That was ${Keys.name(actual)}."
        if (expected.isWord) return "$hit Press ${expected.text.toList().joinToString(" ")} as one chord: ${describe(expected).lowercase()}"
        if (got.isPartOf(want)) {
            val missing = (want - got).buttons
            if (missing == listOf(Button.SHIFT)) return "Right keys. Add Shift with your thumb."
            return "$hit Your ${missing[0].finger.label} has to go down too, before you let go."
        }
        if (want.isPartOf(got)) {
            val extra = (got - want).buttons[0]
            return if (extra.finger == Finger.THUMB) "$hit Take your thumb off ${place(extra)}."
            else "$hit Your ${extra.finger.label} was down as well."
        }
        val wrong = (got - want).buttons
        val right = (want - got).buttons
        if (wrong.size == 1 && right.size == 1 && wrong[0].finger != Finger.THUMB && right[0].finger != Finger.THUMB) {
            val (w, r) = wrong[0] to right[0]
            if (w.finger != r.finger) return "$hit You used your ${w.finger.label}. It's your ${r.finger.label}."
            val fix = when (r.column) {
                Column.CURL -> "Curl your ${r.finger.label} in more."
                Column.REACH -> "Reach your ${r.finger.label} out further."
                else -> if (w.column == Column.REACH) "Your ${w.finger.label} reached too far. Stay home." else
                    "Your ${w.finger.label} curled in too far. Stay home."
            }
            return "$hit $fix"
        }
        return "$hit ${describe(expected)}"
    }
}
