package io.github.thien21112005.slash.core

object Geometry {
    fun clamp(value: Float, min: Float, max: Float): Float =
        if (value < min) min else if (value > max) max else value

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun distanceSq(a: Vec2, b: Vec2): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        return dx * dx + dy * dy
    }

    /** Closest point to [c] on segment [a]–[b]. */
    fun closestPointOnSegment(a: Vec2, b: Vec2, c: Vec2): Vec2 {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq == 0f) return a
        val t = clamp(((c.x - a.x) * abx + (c.y - a.y) * aby) / lenSq, 0f, 1f)
        return Vec2(a.x + abx * t, a.y + aby * t)
    }

    /** True when segment [a]–[b] touches the circle at [center] with [radius]. */
    fun segmentIntersectsCircle(a: Vec2, b: Vec2, center: Vec2, radius: Float): Boolean =
        distanceSq(closestPointOnSegment(a, b, center), center) <= radius * radius
}
