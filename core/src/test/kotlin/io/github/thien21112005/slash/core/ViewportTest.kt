package io.github.thien21112005.slash.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ViewportTest {
    @Test
    fun `typical 20 by 9 phone gets an integer scale with side bars`() {
        val vp = Viewport.fit(2400, 1080)
        assertEquals(3f, vp.scale)
        assertEquals(1920f, vp.width)
        assertEquals(1080f, vp.height)
        assertEquals(240f, vp.offsetX)
        assertEquals(0f, vp.offsetY)
    }

    @Test
    fun `non pixel perfect fit fills the limiting side`() {
        val vp = Viewport.fit(2400, 1080, pixelPerfect = false)
        assertEquals(3f, vp.scale) // height-limited: 1080 / 360
        val wide = Viewport.fit(1000, 1000, pixelPerfect = false)
        assertEquals(1000f / 640f, wide.scale)
    }

    @Test
    fun `screens smaller than the game scale down fractionally`() {
        val vp = Viewport.fit(320, 180)
        assertEquals(0.5f, vp.scale)
    }

    @Test
    fun `touch positions map back to game coordinates`() {
        val vp = Viewport.fit(2400, 1080)
        assertEquals(Vec2(0f, 0f), vp.toGame(240f, 0f))
        assertEquals(Vec2(320f, 180f), vp.toGame(1200f, 540f))
    }
}
