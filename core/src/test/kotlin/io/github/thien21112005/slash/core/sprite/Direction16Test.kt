package io.github.thien21112005.slash.core.sprite

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.math.cos
import kotlin.math.sin

class Direction16Test {
    private val eps = 1e-5f

    private fun deg(d: Double) = Pair(sin(Math.toRadians(d)).toFloat(), -cos(Math.toRadians(d)).toFloat())

    @Test
    fun `main directions`() {
        assertEquals(0, Direction16.nearest(0f, -1f)) // up
        assertEquals(4, Direction16.nearest(1f, 0f)) // right
        assertEquals(8, Direction16.nearest(0f, 1f)) // down
        assertEquals(12, Direction16.nearest(-1f, 0f)) // left
        assertEquals(2, Direction16.nearest(1f, -1f)) // up right
    }

    @Test
    fun `just left of up wraps to the last direction`() {
        val (x, y) = deg(-20.0)
        assertEquals(15, Direction16.nearest(x, y))
        val (x2, y2) = deg(-5.0)
        assertEquals(0, Direction16.nearest(x2, y2))
    }

    @Test
    fun `stable keeps the previous direction near a boundary`() {
        // 12 degrees is past the 11.25 degree boundary between 0 and 1, but within hysteresis.
        val (x, y) = deg(12.0)
        assertEquals(1, Direction16.nearest(x, y))
        assertEquals(0, Direction16.stable(x, y, previous = 0))
        val (x2, y2) = deg(20.0)
        assertEquals(1, Direction16.stable(x2, y2, previous = 0))
    }

    @Test
    fun `stable works across the wrap`() {
        val (x, y) = deg(-12.0)
        assertEquals(0, Direction16.stable(x, y, previous = 0))
        assertEquals(15, Direction16.stable(x, y, previous = -1))
    }

    @Test
    fun `unit vectors match the directions`() {
        assertEquals(0f, Direction16.unitX(0), eps)
        assertEquals(-1f, Direction16.unitY(0), eps)
        assertEquals(1f, Direction16.unitX(4), eps)
        assertEquals(0f, Direction16.unitY(4), eps)
        assertEquals(1f, Direction16.unitY(8), eps)
    }
}
