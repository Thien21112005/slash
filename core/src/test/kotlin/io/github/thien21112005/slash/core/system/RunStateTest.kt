package io.github.thien21112005.slash.core.system

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RunStateTest {
    @Test
    fun `follows the happy path`() {
        val r = RunState()
        assertEquals(Phase.READY, r.phase)
        assertTrue(r.start())
        assertEquals(Phase.COUNTDOWN, r.phase)
        assertTrue(r.go())
        assertEquals(Phase.PLAYING, r.phase)
        assertTrue(r.pause())
        assertEquals(Phase.PAUSED, r.phase)
        assertTrue(r.resume())
        assertTrue(r.end())
        assertEquals(Phase.OVER, r.phase)
    }

    @Test
    fun `rejects invalid transitions`() {
        val r = RunState()
        assertFalse(r.pause())
        assertFalse(r.resume())
        assertFalse(r.end())
        assertFalse(r.go())
        r.start()
        assertFalse(r.start())
        assertFalse(r.end())
        r.go()
        r.end()
        assertFalse(r.pause())
        assertFalse(r.start())
        assertEquals(Phase.OVER, r.phase)
    }

    @Test
    fun `cannot end while paused`() {
        val r = RunState()
        r.start()
        r.go()
        r.pause()
        assertFalse(r.end())
        assertEquals(Phase.PAUSED, r.phase)
    }

    @Test
    fun `resuming returns to the phase that was paused`() {
        val r = RunState()
        r.start()
        assertTrue(r.pause())
        assertTrue(r.isActive)
        r.resume()
        assertEquals(Phase.COUNTDOWN, r.phase)
        r.go()
        r.pause()
        r.resume()
        assertEquals(Phase.PLAYING, r.phase)
    }

    @Test
    fun `reset returns to ready from anywhere`() {
        val r = RunState()
        r.start()
        r.go()
        r.end()
        r.reset()
        assertEquals(Phase.READY, r.phase)
        assertTrue(r.start())
    }
}
