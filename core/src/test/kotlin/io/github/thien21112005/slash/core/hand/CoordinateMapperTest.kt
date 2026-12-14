package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CoordinateMapperTest {
    private val eps = 1e-5f

    private fun assertVec(expected: Vec2, actual: Vec2) {
        assertEquals(expected.x, actual.x, eps)
        assertEquals(expected.y, actual.y, eps)
    }

    @Test
    fun `center stays at the center`() {
        assertVec(Vec2(0.5f, 0.5f), CoordinateMapper.toPlayArea(0.5f, 0.5f, margin = 0.1f))
    }

    @Test
    fun `inner edge of the margin reaches the play area border`() {
        assertVec(Vec2(0f, 0f), CoordinateMapper.toPlayArea(0.1f, 0.1f, margin = 0.1f))
        assertVec(Vec2(1f, 1f), CoordinateMapper.toPlayArea(0.9f, 0.9f, margin = 0.1f))
    }

    @Test
    fun `positions inside the margin are clamped`() {
        assertVec(Vec2(0f, 1f), CoordinateMapper.toPlayArea(0.02f, 0.97f, margin = 0.1f))
        assertVec(Vec2(1f, 0f), CoordinateMapper.toPlayArea(1.2f, -0.3f, margin = 0.1f))
    }

    @Test
    fun `margin stretches movement proportionally`() {
        // With a 0.1 margin the usable span is 0.8, so 0.3 maps to (0.3 - 0.1) / 0.8 = 0.25.
        assertVec(Vec2(0.25f, 0.75f), CoordinateMapper.toPlayArea(0.3f, 0.7f, margin = 0.1f))
    }

    @Test
    fun `zero margin is identity inside the frame`() {
        assertVec(Vec2(0.3f, 0.8f), CoordinateMapper.toPlayArea(0.3f, 0.8f, margin = 0f))
    }

    @Test
    fun `rejects margins that leave no usable span`() {
        assertThrows<IllegalArgumentException> { CoordinateMapper.toPlayArea(0.5f, 0.5f, margin = 0.5f) }
        assertThrows<IllegalArgumentException> { CoordinateMapper.toPlayArea(0.5f, 0.5f, margin = -0.1f) }
    }
}
