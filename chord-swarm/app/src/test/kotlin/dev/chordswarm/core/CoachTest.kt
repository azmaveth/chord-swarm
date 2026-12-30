package dev.chordswarm.core

import kotlin.test.Test
import kotlin.test.assertEquals

class CoachTest {
    private fun say(want: String, got: Char?) = Coach.diagnose(Layout.target(want), got)

    @Test fun `names the actual mistake`() {
        assertEquals("That was o. Your middle finger reached too far. Stay home.", say("e", 'o'))
        assertEquals("That was i. Your middle finger curled in too far. Stay home.", say("e", 'i'))
        assertEquals("That was e. Reach your middle finger out further.", say("o", 'e'))
        assertEquals("That was e. Curl your middle finger in more.", say("i", 'e'))
        assertEquals("That was t. You used your ring finger. It's your middle finger.", say("e", 't'))
        assertEquals("That was i. Your index finger has to go down too, before you let go.", say("c", 'i'))
        assertEquals("That was space. Your middle finger has to go down too, before you let go.", say("c", ' '))
        assertEquals("That was c. Your index finger was down as well.", say("i", 'c'))
        assertEquals("Right keys. Add Shift with your thumb.", say("A", 'a'))
        assertEquals("That was A. Take your thumb off Shift.", say("a", 'A'))
        assertEquals("Middle finger, home.", say("e", null))
    }

    @Test fun `describes chords`() {
        fun d(t: String) = Coach.describe(Layout.target(t))
        assertEquals("Pinky, reaching out.", d("s"))
        assertEquals("Hold space, add middle finger curled in.", d("c"))
        assertEquals("Hold space, add middle finger home and ring finger home.", d("p"))
        assertEquals("Index reaching out, middle home.", d("\n"))
        assertEquals("Thumb on Shift. Pinky, curled in.", d("A"))
        assertEquals("Thumb on Num. Middle finger, home.", d(Keys.UP.toString()))
        assertEquals("Middle home, ring home, pinky home.", d("the"))
    }
}
