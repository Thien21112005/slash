package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig.Difficulty
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DifficultyDirectorTest {
    private val eps = 1e-5f

    @Test
    fun `starts slow and ends at the floor`() {
        assertEquals(Difficulty.START_INTERVAL_SEC, DifficultyDirector.intervalSec(0f), eps)
        assertEquals(Difficulty.MIN_INTERVAL_SEC, DifficultyDirector.intervalSec(Difficulty.RAMP_SEC), eps)
        assertEquals(Difficulty.MIN_INTERVAL_SEC, DifficultyDirector.intervalSec(10_000f), eps)
    }

    @Test
    fun `interval never grows as the run goes on`() {
        var last = Float.MAX_VALUE
        var t = 0f
        while (t <= Difficulty.RAMP_SEC + 10f) {
            val interval = DifficultyDirector.intervalSec(t)
            assertTrue(interval <= last + eps, "interval grew at $t")
            last = interval
            t += 0.5f
        }
    }

    @Test
    fun `bomb chance rises to a ceiling`() {
        assertEquals(Difficulty.START_BOMB_CHANCE, DifficultyDirector.bombChance(0f), eps)
        assertEquals(Difficulty.MAX_BOMB_CHANCE, DifficultyDirector.bombChance(1_000f), eps)
    }

    @Test
    fun `groups unlock over time`() {
        assertEquals(1, DifficultyDirector.groupSize(0f, 0f))
        assertEquals(1, DifficultyDirector.groupSize(Difficulty.PAIRS_AFTER_SEC - 1f, 0f))
        assertEquals(2, DifficultyDirector.groupSize(Difficulty.PAIRS_AFTER_SEC, 0f))
        assertEquals(3, DifficultyDirector.groupSize(Difficulty.TRIPLES_AFTER_SEC, 0f))
        assertEquals(2, DifficultyDirector.groupSize(Difficulty.TRIPLES_AFTER_SEC, Difficulty.TRIPLE_CHANCE + 0.01f))
        assertEquals(1, DifficultyDirector.groupSize(Difficulty.TRIPLES_AFTER_SEC, 0.99f))
    }
}
