package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class HandSelectorTest {
    private fun hand(x: Float, y: Float = 0.5f, score: Float = 0.9f) = HandCandidate(Vec2(x, y), score)

    @Test
    fun `a single hand is followed`() {
        val s = HandSelector(maxJump = 0.25f)
        assertEquals(0, s.select(listOf(hand(0.3f))))
    }

    @Test
    fun `with nothing followed yet the best score wins`() {
        val s = HandSelector(maxJump = 0.25f)
        assertEquals(1, s.select(listOf(hand(0.2f, score = 0.7f), hand(0.8f, score = 0.95f))))
    }

    @Test
    fun `keeps the hand nearest to the one followed last`() {
        val s = HandSelector(maxJump = 0.25f)
        s.select(listOf(hand(0.2f)))
        // The model may list hands in any order and the other hand may score higher.
        assertEquals(1, s.select(listOf(hand(0.8f, score = 0.99f), hand(0.25f, score = 0.7f))))
        assertEquals(0, s.select(listOf(hand(0.3f, score = 0.7f), hand(0.75f, score = 0.99f))))
    }

    @Test
    fun `switches to the best hand when the followed one is gone`() {
        val s = HandSelector(maxJump = 0.25f)
        s.select(listOf(hand(0.2f)))
        assertEquals(1, s.select(listOf(hand(0.6f, score = 0.6f), hand(0.9f, score = 0.9f))))
    }

    @Test
    fun `an empty frame forgets the followed hand`() {
        val s = HandSelector(maxJump = 0.25f)
        s.select(listOf(hand(0.2f)))
        assertNull(s.select(emptyList()))
        assertEquals(1, s.select(listOf(hand(0.25f, score = 0.6f), hand(0.9f, score = 0.9f))))
    }

    @Test
    fun `reset forgets the followed hand`() {
        val s = HandSelector(maxJump = 0.25f)
        s.select(listOf(hand(0.2f)))
        s.reset()
        assertEquals(1, s.select(listOf(hand(0.25f, score = 0.6f), hand(0.9f, score = 0.9f))))
    }

    @Test
    fun `rejects a non positive jump`() {
        assertThrows<IllegalArgumentException> { HandSelector(maxJump = 0f) }
    }
}
