package io.github.thien21112005.slash.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GeometryTest {
    private val circle = Vec2(50f, 50f)

    @Test
    fun `clamp keeps values in range`() {
        assertEquals(0f, Geometry.clamp(-1f, 0f, 1f))
        assertEquals(1f, Geometry.clamp(2f, 0f, 1f))
        assertEquals(0.5f, Geometry.clamp(0.5f, 0f, 1f))
    }

    @Test
    fun `lerp interpolates linearly`() {
        assertEquals(12.5f, Geometry.lerp(10f, 20f, 0.25f))
    }

    @Test
    fun `closest point on zero-length segment is the endpoint`() {
        assertEquals(Vec2(1f, 1f), Geometry.closestPointOnSegment(Vec2(1f, 1f), Vec2(1f, 1f), Vec2(5f, 5f)))
    }

    @Test
    fun `closest point is clamped to the segment`() {
        assertEquals(Vec2(10f, 0f), Geometry.closestPointOnSegment(Vec2(0f, 0f), Vec2(10f, 0f), Vec2(20f, 5f)))
    }

    @Test
    fun `fast slash hits a target lying between two samples`() {
        // Neither endpoint is inside the circle, but the segment passes through it.
        assertTrue(Geometry.segmentIntersectsCircle(Vec2(0f, 50f), Vec2(100f, 50f), circle, 10f))
    }

    @Test
    fun `segment outside the radius misses`() {
        assertFalse(Geometry.segmentIntersectsCircle(Vec2(0f, 70f), Vec2(100f, 70f), circle, 10f))
    }

    @Test
    fun `segment stopping before the circle misses`() {
        assertFalse(Geometry.segmentIntersectsCircle(Vec2(0f, 50f), Vec2(30f, 50f), circle, 10f))
    }

    @Test
    fun `touching the edge counts as a hit`() {
        assertTrue(Geometry.segmentIntersectsCircle(Vec2(0f, 60f), Vec2(100f, 60f), circle, 10f))
    }
}
