package dev.chordswarm.core

import kotlin.math.exp
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Plays the whole game with simulated people. A key takes [start] ms at first and speeds up with practice toward
 * [floor]; [errors] is the share of presses that go wrong.
 */
class Player(val start: Double, val floor: Double, val errors: Double, seed: Int) {
    val random = Random(seed)
    val seen = mutableMapOf<String, Int>()
    fun delay(id: String): Double {
        val n = seen.merge(id, 1, Int::plus)!!
        return (floor + (start - floor) * exp(-n / 25.0)) * random.nextDouble(0.7, 1.4)
    }

    data class Game(val level: Int, val won: Boolean, val shield: Int, val seconds: Int, val wpm: Double, val accuracy: Double, val hits: Int)

    fun play(engine: Engine, level: Int, maxSeconds: Int = 3000): Game {
        var now = 0.0
        var press = -1.0
        var planned: Triple<Int, Int, Boolean>? = null
        while (!engine.over && now < maxSeconds * 1000) {
            engine.update(16f); now += 16
            engine.drain()
            val h = engine.hint ?: continue
            val plan = Triple(h.enemy!!.id, h.enemy.typed * 100 + h.enemy.phrasesLeft.size, engine.jammed)
            if (press < 0 || (plan != planned && engine.target == null)) {
                planned = plan
                press = now + delay(h.target.text)
            }
            if (now < press) continue
            press = -1.0
            if (random.nextDouble() < errors) engine.type("etaoinshr".random(random), now.toLong())
            else h.target.text.forEachIndexed { i, c -> engine.type(c, now.toLong() + i * 10) }
        }
        return Game(level, engine.won, engine.shield, (now / 1000).toInt(), engine.wpm, engine.accuracy, engine.hits)
    }
}

class PlayerTest {
    private fun campaign(name: String, start: Double, floor: Double, errors: Double, maxRetries: Int): List<Player.Game> {
        val profile = Profile()
        val games = mutableListOf<Player.Game>()
        val player = Player(start, floor, errors, 7)
        for (level in Curriculum.levels) {
            var tries = 0
            do {
                val engine = Engine(profile.script(level), profile.mastery, profile.rules(level), Random(level.id * 31 + tries))
                games += player.play(engine, level.id)
                profile.finish(level, engine, 1)
                tries++
            } while (!engine.won && tries <= maxRetries)
            assertTrue(level.id in profile.results, "$name is stuck on level ${level.id}: ${games.takeLast(tries)}")
        }
        val won = games.filter { it.won }
        println("%-9s games %d lost %d | seconds %d..%d avg %.0f | wpm %.1f..%.1f | shield left avg %.1f | ease %.2f | total %.0f min".format(
            name, games.size, games.size - won.size, won.minOf { it.seconds }, won.maxOf { it.seconds }, won.map { it.seconds }.average(),
            games.minOf { it.wpm }, games.maxOf { it.wpm }, won.map { it.shield }.average(), profile.ease, games.sumOf { it.seconds } / 60.0))
        return games
    }

    @Test fun `a slow beginner gets through`() {
        val g = campaign("beginner", 4500.0, 1600.0, 0.12, 3)
        assertTrue(g.count { !it.won } <= 6)
        assertTrue(g.all { it.seconds < 330 }, "${g.maxOf { it.seconds }} s is too long for one sitting")
    }
    @Test fun `an average learner gets through`() {
        val g = campaign("average", 3000.0, 700.0, 0.08, 2)
        assertTrue(g.count { !it.won } <= 5)
    }
    @Test fun `a quick typist is still under pressure`() {
        val g = campaign("quick", 900.0, 260.0, 0.05, 2)
        assertTrue(g.filter { it.won }.map { it.shield }.average() < 4.95, "never loses any shield")
    }

    @Test fun `endless play ends for everyone, later for better players`() {
        fun waves(start: Double, floor: Double, errors: Double) = (1..5).map { seed ->
            val profile = Profile()
            for (l in Curriculum.levels.take(13)) profile.results[l.id] = LevelResult(1, 0)
            val engine = Engine(profile.endlessScript(), profile.mastery, profile.rules(null), Random(seed))
            Player(start, floor, errors, seed).play(engine, 0, 7200).let { g -> println("endless $start: wave ${engine.waveNumber}, ${g.seconds} s, ${"%.1f".format(g.wpm)} wpm, ${engine.score} points"); assertTrue(engine.over); engine.waveNumber }
        }.average()
        assertTrue(waves(900.0, 260.0, 0.04) > waves(3000.0, 1200.0, 0.12))
    }
}
