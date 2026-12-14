package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.math.exp

class CursorFollowerTest {
    private val eps = 1e-4f

    @Test
    fun `appears right at the first sample`() {
        val c = CursorFollower(30f)
        assertEquals(Vec2(0.4f, 0.6f), c.update(Vec2(0.4f, 0.6f), 0))
    }

    @Test
    fun `eases toward a new sample over frames`() {
        val c = CursorFollower(30f)
        c.update(Vec2(0f, 0f), 0)
        val p = c.update(Vec2(1f, 0f), 16)!!
        assertEquals(1f - exp(-16f / 30f), p.x, eps)
        var x = p.x
        for (i in 2..20) x = c.update(Vec2(1f, 0f), i * 16L)!!.x
        assertEquals(1f, x, 0.01f)
    }

    @Test
    fun `no time passed means no movement`() {
        val c = CursorFollower(30f)
        c.update(Vec2(0f, 0f), 100)
        assertEquals(Vec2(0f, 0f), c.update(Vec2(1f, 1f), 100))
    }

    @Test
    fun `hides with the hand and reappears at the new sample`() {
        val c = CursorFollower(30f)
        c.update(Vec2(0f, 0f), 0)
        assertNull(c.update(null, 16))
        assertEquals(Vec2(0.9f, 0.9f), c.update(Vec2(0.9f, 0.9f), 32))
    }

    @Test
    fun `rejects a non positive time constant`() {
        assertThrows<IllegalArgumentException> { CursorFollower(0f) }
    }
}
