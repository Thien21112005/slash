package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PalmCenterTest {
    private val eps = 1e-5f

    @Test
    fun `averages the wrist and the finger base knuckles`() {
        // 21 landmarks; only 0, 5, 9, 13 and 17 should count.
        val hand = List(21) { i ->
            when (i) {
                0 -> Vec2(0.5f, 0.9f)
                5 -> Vec2(0.4f, 0.6f)
                9 -> Vec2(0.5f, 0.55f)
                13 -> Vec2(0.6f, 0.6f)
                17 -> Vec2(0.7f, 0.65f)
                else -> Vec2(0f, 0f)
            }
        }
        val c = PalmCenter.of { hand[it] }
        assertEquals(0.54f, c.x, eps)
        assertEquals(0.66f, c.y, eps)
    }

    @Test
    fun `missing landmarks surface as an error`() {
        val tooShort = List(10) { Vec2(0.5f, 0.5f) }
        assertThrows<IndexOutOfBoundsException> { PalmCenter.of { tooShort[it] } }
    }
}
