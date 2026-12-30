package dev.chordswarm.core

enum class Finger(val label: String) {
    THUMB("thumb"), INDEX("index finger"), MIDDLE("middle finger"), RING("ring finger"), PINKY("pinky")
}

/** Columns in a left hand. The config calls them R, M and L, as seen facing the keys. */
enum class Column { CURL, HOME, REACH }

/** [code] is the button's name in the Tuner's chord notation. */
enum class Button(val code: String, val finger: Finger, val column: Column?) {
    NUM("T1", Finger.THUMB, null), ALT("T2", Finger.THUMB, null),
    CTRL("T3", Finger.THUMB, null), SHIFT("T4", Finger.THUMB, null),
    R1("1R", Finger.INDEX, Column.CURL), M1("1M", Finger.INDEX, Column.HOME), L1("1L", Finger.INDEX, Column.REACH),
    R2("2R", Finger.MIDDLE, Column.CURL), M2("2M", Finger.MIDDLE, Column.HOME), L2("2L", Finger.MIDDLE, Column.REACH),
    R3("3R", Finger.RING, Column.CURL), M3("3M", Finger.RING, Column.HOME), L3("3L", Finger.RING, Column.REACH),
    R4("4R", Finger.PINKY, Column.CURL), M4("4M", Finger.PINKY, Column.HOME), L4("4L", Finger.PINKY, Column.REACH);

    companion object {
        val thumbs = listOf(NUM, ALT, CTRL, SHIFT)

        /** Finger rows, index to pinky, each from curl to reach: the order you see from behind. */
        val rows = listOf(listOf(R1, M1, L1), listOf(R2, M2, L2), listOf(R3, M3, L3), listOf(R4, M4, L4))
        private val byCode = entries.associateBy { it.code }
        fun of(code: String) = byCode.getValue(code)
    }
}

@JvmInline
value class Chord(val mask: Int) {
    val buttons: List<Button> get() = Button.entries.filter { it in this }
    val size: Int get() = mask.countOneBits()
    operator fun contains(b: Button) = mask and (1 shl b.ordinal) != 0
    operator fun plus(b: Button) = Chord(mask or (1 shl b.ordinal))
    operator fun minus(other: Chord) = Chord(mask and other.mask.inv())
    fun isPartOf(other: Chord) = mask != other.mask && mask and other.mask == mask
    fun on(finger: Finger): Button? = buttons.firstOrNull { it.finger == finger }

    companion object {
        val NONE = Chord(0)
        fun of(vararg b: Button) = b.fold(NONE) { c, x -> c + x }
        fun parse(s: String) = s.split("+").fold(NONE) { c, code -> c + Button.of(code) }
    }
}

/** Keys without a printable character, as single chars so that any text to type is a plain String. */
object Keys {
    const val BACKSPACE = '\b'
    const val TAB = '\t'
    const val ENTER = '\n'
    const val ESC = '\u001B'
    const val DELETE = '\u007F'
    const val LEFT = '\uE000'
    const val UP = '\uE001'
    const val RIGHT = '\uE002'
    const val DOWN = '\uE003'
    const val HOME = '\uE004'
    const val END = '\uE005'
    const val PAGE_UP = '\uE006'
    const val PAGE_DOWN = '\uE007'

    /** config token, char, label on screen, spoken name */
    private class Special(val token: String, val char: Char, val glyph: String, val name: String)

    private val specials = listOf(
        Special("<SPACE>", ' ', "␣", "space"), Special("<BS>", BACKSPACE, "⌫", "backspace"),
        Special("<TAB>", TAB, "⇥", "tab"), Special("<ENTER>", ENTER, "⏎", "enter"),
        Special("<ESC>", ESC, "esc", "escape"), Special("<DEL>", DELETE, "del", "delete"),
        Special("<LEFT>", LEFT, "←", "left"), Special("<UP>", UP, "↑", "up"),
        Special("<RIGHT>", RIGHT, "→", "right"), Special("<DOWN>", DOWN, "↓", "down"),
        Special("<HOME>", HOME, "home", "home"), Special("<END>", END, "end", "end"),
        Special("<PGUP>", PAGE_UP, "pg↑", "page up"), Special("<PGDN>", PAGE_DOWN, "pg↓", "page down"),
    )
    private val byToken = specials.associateBy { it.token }
    private val byChar = specials.associateBy { it.char }
    private val punctuation = mapOf(
        '.' to "period", ',' to "comma", '\'' to "apostrophe", '"' to "quote", '`' to "backtick", '-' to "hyphen",
        '_' to "underscore", '|' to "pipe", '~' to "tilde", '^' to "caret", ':' to "colon", ';' to "semicolon",
    )

    fun fromToken(token: String): Char = byToken[token]?.char ?: token.single()
    fun glyph(c: Char): String = byChar[c]?.glyph ?: c.toString()
    fun name(c: Char): String = byChar[c]?.name ?: punctuation[c] ?: c.toString()
}

/** Something to press in one go: a key, or a word chord. */
data class Target(val text: String, val chord: Chord) {
    val isWord get() = text.length > 1
    val glyph get() = if (isWord) text else Keys.glyph(text[0])
    val name get() = if (isWord) "“$text”" else Keys.name(text[0])
}

object Layout {
    /** Some symbols have two chords. The first with the fewest buttons is the one to learn. */
    private val chords: Map<Char, Chord>
    private val words: Map<String, Chord> = LayoutData.words.associate { (chord, word) -> word to Chord.parse(chord) }
    private val outputs: Map<Chord, String>

    init {
        val all = LayoutData.keys.map { (chord, token) -> Keys.fromToken(token) to Chord.parse(chord) }
        val base = all.groupBy({ it.first }, { it.second }).mapValues { (_, list) -> list.minBy { it.size } }
        val capitals = ('a'..'z').associate { it.uppercaseChar() to base.getValue(it) + Button.SHIFT }
        chords = base + capitals
        outputs = all.associate { (c, chord) -> chord to c.toString() } +
            capitals.map { (c, chord) -> chord to c.toString() } + words.map { (w, chord) -> chord to w }
    }

    fun chord(c: Char): Chord? = chords[c]
    fun target(c: Char) = Target(c.toString(), chords.getValue(c))
    fun word(w: String) = Target(w, words.getValue(w))
    fun target(text: String) = if (text.length == 1) target(text[0]) else word(text)
    fun output(chord: Chord): String? = outputs[chord]
    val wordChords: Collection<String> get() = words.keys
}
