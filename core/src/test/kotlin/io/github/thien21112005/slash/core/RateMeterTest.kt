package io.github.thien21112005.slash.core

import io.github.thien21112005.slash.core.hand.NoHandFeed
import io.github.thien21112005.slash.core.hand.TrackingStats
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RateMeterTest {
    private val eps = 1e-3f

    @Test
    fun `zero until two events`() {
        val m = RateMeter()
        assertEquals(0f, m.tick(1000))
    }

    @Test
    fun `steady events give their rate`() {
        val m = RateMeter(alpha = 0.1f)
        for (i in 0..50) m.tick(i * 40L)
        assertEquals(25f, m.perSecond, eps)
    }

    @Test
    fun `changes are smoothed`() {
        val m = RateMeter(alpha = 0.5f)
        m.tick(0)
        m.tick(100) // 10 per second
        assertEquals(15f, m.tick(150), eps) // halfway to 20
    }

    @Test
    fun `repeated or backwards timestamps are ignored`() {
        val m = RateMeter(alpha = 1f)
        m.tick(0)
        m.tick(50)
        assertEquals(20f, m.tick(50), eps)
        assertEquals(20f, m.tick(10), eps)
    }

    @Test
    fun `reset starts over`() {
        val m = RateMeter()
        m.tick(0)
        m.tick(50)
        m.reset()
        assertEquals(0f, m.perSecond)
        assertEquals(0f, m.tick(1000))
    }

    @Test
    fun `rejects a bad alpha`() {
        assertThrows<IllegalArgumentException> { RateMeter(alpha = 0f) }
    }

    @Test
    fun `feeds without tracking report no stats`() {
        assertEquals(TrackingStats.NONE, NoHandFeed.stats)
    }
}
