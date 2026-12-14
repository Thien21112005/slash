package io.github.thien21112005.slash.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ViewportTest {
    @Test
    fun `typical 9 by 20 phone gets an integer scale with bars above and below`() {
        val vp = Viewport.fit(1080, 2400)
        assertEquals(3f, vp.scale)
        assertEquals(1080f, vp.width)
        assertEquals(1920f, vp.height)
        assertEquals(0f, vp.offsetX)
        assertEquals(240f, vp.offsetY)
    }

    @Test
    fun `non pixel perfect fit fills the limiting side`() {
        val vp = Viewport.fit(1080, 2400, pixelPerfect = false)
        assertEquals(3f, vp.scale) // width-limited: 1080 / 360
        val square = Viewport.fit(1000, 1000, pixelPerfect = false)
        assertEquals(1000f / 640f, square.scale) // height-limited
    }

    @Test
    fun `screens smaller than the game scale down fractionally`() {
        val vp = Viewport.fit(180, 320)
        assertEquals(0.5f, vp.scale)
    }

    @Test
    fun `touch positions map back to game coordinates`() {
        val vp = Viewport.fit(1080, 2400)
        assertEquals(Vec2(0f, 0f), vp.toGame(0f, 240f))
        assertEquals(Vec2(180f, 320f), vp.toGame(540f, 1200f))
    }
}
