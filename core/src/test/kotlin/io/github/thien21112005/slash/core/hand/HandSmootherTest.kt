package io.github.thien21112005.slash.core.hand

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.math.abs

class HandSmootherTest {
    private val eps = 1e-5f

    @Test
    fun `first sample passes through`() {
        val s = HandSmoother(alpha = 0.5f, resetAfterMs = 250)
        val p = s.smooth(0.2f, 0.8f, 1000)
        assertEquals(0.2f, p.x, eps)
        assertEquals(0.8f, p.y, eps)
    }

    @Test
    fun `blends toward new samples by alpha`() {
        val s = HandSmoother(alpha = 0.5f, resetAfterMs = 250)
        s.smooth(0f, 0f, 1000)
        val p = s.smooth(1f, 0.4f, 1033)
        assertEquals(0.5f, p.x, eps)
        assertEquals(0.2f, p.y, eps)
    }

    @Test
    fun `alpha of one disables smoothing`() {
        val s = HandSmoother(alpha = 1f, resetAfterMs = 250)
        s.smooth(0f, 0f, 1000)
        assertEquals(0.9f, s.smooth(0.9f, 0.1f, 1033).x, eps)
    }

    @Test
    fun `reduces jitter around a still hand`() {
        val s = HandSmoother(alpha = 0.3f, resetAfterMs = 250)
        var t = 0L
        var maxDeviation = 0f
        repeat(60) { i ->
            val noisy = 0.5f + if (i % 2 == 0) 0.02f else -0.02f
            val p = s.smooth(noisy, 0.5f, t)
            if (i > 10) maxDeviation = maxOf(maxDeviation, abs(p.x - 0.5f))
            t += 33
        }
        assertTrue(maxDeviation < 0.02f, "smoothed jitter $maxDeviation should be below raw jitter 0.02")
    }

    @Test
    fun `restarts after the hand was lost`() {
        val s = HandSmoother(alpha = 0.2f, resetAfterMs = 250)
        s.smooth(0.1f, 0.1f, 1000)
        val p = s.smooth(0.9f, 0.9f, 1400)
        assertEquals(0.9f, p.x, eps)
        assertEquals(0.9f, p.y, eps)
    }

    @Test
    fun `restarts when time goes backwards`() {
        val s = HandSmoother(alpha = 0.2f, resetAfterMs = 250)
        s.smooth(0.1f, 0.1f, 1000)
        assertEquals(0.7f, s.smooth(0.7f, 0.7f, 900).x, eps)
    }

    @Test
    fun `explicit reset restarts`() {
        val s = HandSmoother(alpha = 0.2f, resetAfterMs = 250)
        s.smooth(0.1f, 0.1f, 1000)
        s.reset()
        assertEquals(0.6f, s.smooth(0.6f, 0.6f, 1010).x, eps)
    }

    @Test
    fun `rejects invalid alpha`() {
        assertThrows<IllegalArgumentException> { HandSmoother(alpha = 0f) }
        assertThrows<IllegalArgumentException> { HandSmoother(alpha = 1.5f) }
    }
}
