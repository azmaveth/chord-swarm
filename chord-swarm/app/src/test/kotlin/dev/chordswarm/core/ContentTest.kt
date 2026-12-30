package dev.chordswarm.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ContentTest {
    @Test fun `layout spot checks against the Tuner chart`() {
        fun chord(s: String) = Chord.parse(s)
        assertEquals(chord("2M"), Layout.chord('e'))
        assertEquals(chord("1M"), Layout.chord(' '))
        assertEquals(chord("1M+2R"), Layout.chord('c'))
        assertEquals(chord("1M+2M+4M"), Layout.chord('q'))
        assertEquals(chord("T4+4R"), Layout.chord('A'))
        assertEquals(chord("1L+2M"), Layout.chord('\n'))
        assertEquals(chord("1L+2R"), Layout.chord('-'), "of two chords for a hyphen, teach the shorter")
        assertEquals("the", Layout.output(chord("2M+3M+4M")))
        assertEquals("\\", Layout.output(chord("1L+2M+3L")))
    }

    @Test fun `every chord uses at most one button per finger`() {
        for (c in ' '..'~') {
            val chord = assertNotNull(Layout.chord(c), "no chord for '$c'")
            val fingers = chord.buttons.map { it.finger }
            assertEquals(fingers.distinct(), fingers, "'$c'")
        }
    }

    @Test fun `levels teach every printable key exactly once`() {
        val taught = Curriculum.levels.flatMap { it.keys.toList() }
        assertEquals(taught.distinct(), taught)
        val all = Curriculum.available(Curriculum.levels.last { it.chapter == Chapter.CODE })
        assertEquals(emptyList(), (' '..'~').filter { it !in all })
        assertEquals(Layout.wordChords.toSet(), Curriculum.levels.flatMap { it.chords }.toSet())
        assertEquals(Curriculum.levels.size, Curriculum.levels.map { it.bug.name }.distinct().size)
    }

    @Test fun `every level has enough to type with the keys it knows`() {
        for (level in Curriculum.levels) {
            val ok = Curriculum.available(level)
            for (text in level.bosses + level.snippets)
                assertTrue(text.all { it in ok }, "level ${level.id}: '$text' needs ${text.filter { it !in ok }}")
            assertTrue(level.bosses.size >= 3, "level ${level.id}")
            for (text in level.bosses) assertTrue(level.targets.any { it.text in text }, "level ${level.id}: '$text' has no new key")
            val pool = (WordBank.words + level.snippets).filter { w -> w.all { it in ok } && w.length in 2..5 }
            assertTrue(pool.size >= 9, "level ${level.id} has only $pool")
            for (t in level.targets) if (t.text != "\b") {
                val n = (pool + level.bosses).count { t.text in it }
                assertTrue(n >= 2, "level ${level.id}: only $n texts use ${t.name}")
            }
        }
    }

    @Test fun `word bank is plain lowercase`() =
        assertEquals(emptyList(), WordBank.words.filter { w -> w.any { it !in 'a'..'z' } })

    @Test fun `profile survives a round trip`() {
        val p = Profile()
        for (id in listOf(" ", "\n", "\t", "\b", "\\", "-", "a", "the", Keys.LEFT.toString())) p.mastery.hit(id, 1234, false)
        p.mastery.miss("a")
        p.results[3] = LevelResult(2, 4321)
        p.days += listOf(20000L, 20001L)
        p.settings = Settings(sound = false, haptics = true, jam = false, fadeHints = true)
        p.ease = 1.44; p.bestWpm = 12.5; p.bestEndless = 99; p.bestEndlessWave = 4; p.presses = 777
        val q = Profile.decode(p.encode())
        assertEquals(p.encode(), q.encode())
        assertEquals(p.mastery.stats, q.mastery.stats)
        assertEquals(p.settings, q.settings)
        assertEquals(2, q.streak(20001)); assertEquals(2, q.streak(20002)); assertEquals(0, q.streak(20003))
        assertEquals(1, Profile.decode("garbage\nlevel x\nlevel 1 3 50\nkey zz").results.size)
        assertEquals(Profile().encode(), Profile.decode("").encode())
    }
}
