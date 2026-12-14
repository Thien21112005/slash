package io.github.thien21112005.slash.core.hand

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.math.abs
import kotlin.random.Random

class OneEuroFilterTest {
    private val eps = 1e-5f
    private fun filter() = OneEuroFilter(minCutoff = 1f, beta = 5f, dCutoff = 1f, resetAfterMs = 250)

    @Test
    fun `first sample passes through`() {
        val p = filter().filter(0.3f, 0.7f, 1000)
        assertEquals(0.3f, p.x, eps)
        assertEquals(0.7f, p.y, eps)
    }

    @Test
    fun `a still hand jitters far less after filtering`() {
        val f = filter()
        val random = Random(3)
        var rawSpread = 0f
        var outSpread = 0f
        var previousOut = 0.5f
        var previousRaw = 0.5f
        for (i in 0 until 300) {
            val raw = 0.5f + (random.nextFloat() - 0.5f) * 0.01f
            val out = f.filter(raw, 0.5f, i * 33L).x
            if (i > 30) {
                rawSpread += abs(raw - previousRaw)
                outSpread += abs(out - previousOut)
            }
            previousRaw = raw
            previousOut = out
        }
        assertTrue(outSpread < rawSpread * 0.3f, "raw=$rawSpread filtered=$outSpread")
    }

    @Test
    fun `a fast move is followed with little lag`() {
        val f = filter()
        // Three play-area units per second at 30 Hz.
        var out = 0f
        for (i in 0..15) out = f.filter(0.1f * i, 0.5f, i * 33L).x
        val target = 1.5f
        assertTrue(target - out < 0.12f, "lag=${target - out}")
    }

    @Test
    fun `follows faster than a plain low pass at the still cutoff`() {
        val oneEuro = filter()
        val plain = OneEuroFilter(minCutoff = 1f, beta = 0f, dCutoff = 1f, resetAfterMs = 250)
        var a = 0f
        var b = 0f
        for (i in 0..10) {
            a = oneEuro.filter(0.1f * i, 0f, i * 33L).x
            b = plain.filter(0.1f * i, 0f, i * 33L).x
        }
        assertTrue(a > b + 0.3f, "oneEuro=$a plain=$b")
    }

    @Test
    fun `settles on a new position`() {
        val f = filter()
        f.filter(0f, 0f, 0)
        var out = 0f
        for (i in 1..60) out = f.filter(1f, 1f, i * 33L).x
        assertEquals(1f, out, 0.01f)
    }

    @Test
    fun `a repeated timestamp returns the current value`() {
        val f = filter()
        f.filter(0f, 0f, 0)
        val p = f.filter(0.2f, 0f, 33)
        assertEquals(p, f.filter(0.9f, 0.9f, 33))
    }

    @Test
    fun `restarts after a long gap or backwards time`() {
        val f = filter()
        f.filter(0f, 0f, 0)
        assertEquals(0.8f, f.filter(0.8f, 0.8f, 300).x, eps)
        assertEquals(0.1f, f.filter(0.1f, 0.1f, 100).x, eps)
    }

    @Test
    fun `reset takes the next sample as is`() {
        val f = filter()
        f.filter(0f, 0f, 0)
        f.reset()
        assertEquals(0.6f, f.filter(0.6f, 0.6f, 33).x, eps)
    }

    @Test
    fun `rejects invalid settings`() {
        assertThrows<IllegalArgumentException> { OneEuroFilter(minCutoff = 0f) }
        assertThrows<IllegalArgumentException> { OneEuroFilter(beta = -1f) }
    }
}
