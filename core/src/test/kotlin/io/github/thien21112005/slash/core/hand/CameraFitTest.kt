package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.Viewport
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CameraFitTest {
    private val eps = 1e-3f

    @Test
    fun `a 3 by 4 image covers a tall screen by cropping the sides`() {
        val fit = CameraFit.cover(480, 640, 1080, 2400)
        assertEquals(3.75f, fit.scale, eps) // height-limited: 2400 / 640
        assertEquals(1800f, fit.width, eps)
        assertEquals(2400f, fit.height, eps)
        assertEquals(-360f, fit.offsetX, eps)
        assertEquals(0f, fit.offsetY, eps)
    }

    @Test
    fun `a wide screen crops the top and bottom`() {
        val fit = CameraFit.cover(480, 640, 1600, 1200)
        assertEquals(1600f, fit.width, eps)
        assertEquals(-466.667f, fit.offsetY, eps)
    }

    @Test
    fun `the image center lands on the play area center`() {
        val fit = CameraFit.cover(480, 640, 1080, 2400)
        val vp = Viewport.fit(1080, 2400)
        val p = fit.toPlayArea(0.5f, 0.5f, vp)
        assertEquals(0.5f, p.x, eps)
        assertEquals(0.5f, p.y, eps)
    }

    @Test
    fun `a point maps to where it is drawn`() {
        val fit = CameraFit.cover(480, 640, 1080, 2400)
        val vp = Viewport.fit(1080, 2400) // x3 at (0, 240)
        // u = 0.4 is drawn at -360 + 0.4 * 1800 = 360 px, game x 120 of 360.
        // v = 0.25 is drawn at 600 px, game y (600 - 240) / 3 = 120 of 640.
        val p = fit.toPlayArea(0.4f, 0.25f, vp)
        assertEquals(120f / 360f, p.x, eps)
        assertEquals(120f / 640f, p.y, eps)
    }

    @Test
    fun `points in the cropped area clamp to the play area edge`() {
        val fit = CameraFit.cover(480, 640, 1080, 2400)
        val vp = Viewport.fit(1080, 2400)
        assertEquals(Vec2(0f, 0f), fit.toPlayArea(0.05f, 0.02f, vp))
        assertEquals(Vec2(1f, 1f), fit.toPlayArea(0.95f, 0.98f, vp))
    }

    @Test
    fun `rejects empty sizes`() {
        assertThrows<IllegalArgumentException> { CameraFit.cover(0, 640, 1080, 2400) }
        assertThrows<IllegalArgumentException> { CameraFit.cover(480, 640, 1080, 0) }
    }
}
