package dev.chordswarm.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Steps an engine frame by frame with a clock for key events. */
class Table(val engine: Engine) {
    var now = 1_000_000L
    val log = mutableListOf<Fx>()
    fun run(ms: Int) = repeat(ms / 16) { engine.update(16f); now += 16; log += engine.drain() }
    fun type(s: String, gap: Int = 200) = s.forEach { run(gap); engine.type(it, now); log += engine.drain() }
    /** A word chord: all the characters arrive at once. */
    fun burst(s: String) = s.forEach { now += 12; engine.type(it, now); log += engine.drain() }
    fun until(what: () -> Boolean) { var n = 0; while (!what()) { run(16); check(n++ < 100_000) { "never happened" } } }
}

class EngineTest {
    private fun table(level: Int, jam: Boolean = false, fade: Boolean = true, mastery: Mastery = Mastery()) =
        Table(Engine(Profile().script(Curriculum.level(level)), mastery, Rules(jam, fade), Random(1)))

    @Test fun `typing a bug's key removes it`() {
        val t = table(1)
        t.until { t.engine.enemies.isNotEmpty() }
        val e = t.engine.enemies.single()
        t.type(e.text)
        assertFalse(e in t.engine.enemies)
        assertEquals(1, t.engine.hits)
        assertTrue(t.log.any { it is Fx.Kill })
    }

    @Test fun `a wrong key jams until backspace`() {
        val t = table(5, jam = true)
        t.until { t.engine.enemies.isNotEmpty() }
        val e = t.engine.enemies.single()
        val wrong = if (e.text == "x") 'z' else 'x'
        t.type("$wrong")
        assertTrue(t.engine.jammed)
        assertEquals("\b", t.engine.hint!!.target.text)
        t.type(e.text)
        assertTrue(e in t.engine.enemies, "a jammed lamp must not fire")
        t.type("\b" + e.text)
        assertFalse(t.engine.jammed)
        assertFalse(e in t.engine.enemies)
        assertEquals(1, t.engine.misses)
    }

    @Test fun `a misfired word chord counts as one mistake`() {
        val t = table(5)
        t.until { t.engine.enemies.isNotEmpty() }
        t.run(200)
        t.burst("xzx")
        assertEquals(1, t.engine.misses)
    }

    @Test fun `hints fade with mastery and return after a mistake`() {
        val m = Mastery()
        for (id in listOf(" ", "e", "t", "h")) repeat(9) { m.hit(id, 1500, hinted = false) }
        assertEquals(Stage.KNOWN, m["e"].stage)
        val t = table(1, mastery = m)
        t.until { t.engine.enemies.isNotEmpty() }
        assertFalse(t.engine.hint!!.visible)
        t.type("x")
        assertTrue(t.engine.hint!!.visible)
        val always = table(1, fade = false, mastery = m)
        always.until { always.engine.enemies.isNotEmpty() }
        assertTrue(always.engine.hint!!.visible)
    }

    @Test fun `word chords are told apart from spelling`() {
        fun play(send: Table.(String) -> Unit): Pair<Fx.Kill, Mastery> {
            val m = Mastery()
            val t = table(22, mastery = m)
            t.until { t.engine.focus?.kind == Kind.CHORD && t.engine.enemies.size == 1 }
            t.run(900)
            t.send(t.engine.focus!!.text)
            return assertNotNull(t.log.filterIsInstance<Fx.Kill>().firstOrNull { it.enemy.kind == Kind.CHORD }) to m
        }
        val (chord, m1) = play { burst(it) }
        assertTrue(chord.asChord)
        assertEquals(1, m1[chord.enemy.text].correct)
        assertTrue(m1[chord.enemy.text].timeMs > 500, "time runs from when the bug appeared, not between letters")
        val (spelled, m2) = play { type(it) }
        assertFalse(spelled.asChord)
        assertEquals(0, m2[spelled.enemy.text].correct)
    }

    @Test fun `half a word chord can be tried again`() {
        val t = table(22)
        t.until { t.engine.enemies.any { it.text == "the" } && t.engine.focus?.text == "the" }
        t.run(300); t.burst("th")
        t.run(300); t.burst("the")
        assertTrue(t.log.filterIsInstance<Fx.Kill>().any { it.enemy.text == "the" && it.asChord })
        assertEquals(0, t.engine.misses)
    }

    @Test fun `most of a word wave practises what the level teaches`() {
        for (level in Curriculum.levels) if (level.id != Curriculum.backspaceLevel) {
            val t = table(level.id)
            val seen = mutableSetOf<Enemy>()
            while (t.engine.waveNumber < 3 && !t.engine.over) {
                t.run(400)
                t.engine.enemies.filterTo(seen) { it.kind == Kind.WORD }
                t.engine.hint?.let { h -> t.burst(h.target.text) }
            }
            val on = seen.count { e -> level.targets.any { it.text in e.text } }
            assertTrue(on * 10 >= seen.size * 6, "level ${level.id}: only $on of ${seen.size} words, ${seen.map { it.text }}")
        }
    }

    @Test fun `bugs that land cost shield, and none left ends the game`() {
        val t = table(1)
        t.until { t.engine.over }
        assertFalse(t.engine.won)
        assertEquals(0, t.engine.shield)
        assertIs<Fx.Lost>(t.log.last())
    }

    @Test fun `lesson meets each key, mixes them, and asks again after a miss`() {
        val l = Lesson(Curriculum.level(2).targets, Mastery(), Random(3))
        var now = 0L
        fun press(c: Char) = l.type(c, now.also { now += 400 })
        repeat(9) { assertEquals(true, press(l.current!!.text[0])) }
        assertEquals(Lesson.Part.MIX, l.part)
        assertFalse(l.hintVisible)
        assertEquals(false, press('e'))
        assertTrue(l.hintVisible)
        assertNotNull(l.message)
        var n = 0
        while (l.part == Lesson.Part.MIX) { press(l.current!!.text[0]); n++ }
        assertEquals(10, n)
    }

    @Test fun `lesson wants a word chord in one press`() {
        val l = Lesson(listOf(Layout.word("the")), Mastery())
        assertNull(l.type('t', 0)); assertNull(l.type('h', 300)); assertNull(l.type('e', 600))
        assertEquals(0, l.reps)
        assertTrue("at once" in l.message!!)
        assertNull(l.type('t', 2000)); assertNull(l.type('h', 2012)); assertEquals(true, l.type('e', 2024))
        assertEquals(1, l.reps)
    }
}
