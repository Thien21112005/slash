package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig.Combo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ComboSystemTest {
    /** Hits far enough apart to never form a multi-slash. */
    private fun ComboSystem.hitApart(times: Int, start: Long = 0L): HitScore {
        var last: HitScore? = null
        repeat(times) { i -> last = onHit(10, start + i * 1000L) }
        return last!!
    }

    @Test
    fun `multiplier climbs every step and stops at the max`() {
        val c = ComboSystem()
        assertEquals(1, c.multiplier)
        c.hitApart(Combo.STEP - 1)
        assertEquals(1, c.multiplier)
        c.hitApart(1, start = 100_000L)
        assertEquals(2, c.multiplier)
        assertEquals(Combo.MAX_MULTIPLIER, ComboSystem.multiplierFor(1_000))
    }

    @Test
    fun `points use the multiplier after the hit`() {
        val c = ComboSystem()
        c.hitApart(Combo.STEP - 1)
        val hit = c.onHit(10, 500_000L)
        assertEquals(2, hit.multiplier)
        assertEquals(20, hit.points)
        assertEquals(Combo.STEP, hit.streak)
    }

    @Test
    fun `hits in one swing earn a growing bonus`() {
        val c = ComboSystem()
        val first = c.onHit(10, 1000L)
        val second = c.onHit(10, 1000L + Combo.MULTI_WINDOW_MS)
        val third = c.onHit(10, 1000L + Combo.MULTI_WINDOW_MS + 10)
        assertEquals(1, first.burst)
        assertEquals(2, second.burst)
        assertEquals(3, third.burst)
        assertEquals(10, first.points)
        assertEquals(10 + Combo.MULTI_BONUS, second.points)
        assertEquals(10 + 2 * Combo.MULTI_BONUS, third.points)
        val later = c.onHit(10, 10_000L)
        assertEquals(1, later.burst)
    }

    @Test
    fun `breaking the streak keeps the best`() {
        val c = ComboSystem()
        c.hitApart(7)
        c.breakStreak()
        assertEquals(0, c.streak)
        assertEquals(1, c.multiplier)
        assertEquals(7, c.bestStreak)
        c.hitApart(3, start = 100_000L)
        assertEquals(7, c.bestStreak)
        c.reset()
        assertEquals(0, c.bestStreak)
    }
}
