package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Geometry
import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.SlashSource
import io.github.thien21112005.slash.core.Vec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.random.Random

class SlashDetectorTest {
    private val eps = 1e-3f

    /** 360x640 play area; a horizontal step of 0.1 in 33 ms is about 3 widths per second. */
    private fun detector() = SlashDetector(
        speedThreshold = 1.5f,
        releaseRatio = 0.6f,
        minSamples = 2,
        cooldownMs = 80,
        minConfidence = 0.6f,
        maxDtMs = 150,
        width = 360f,
        height = 640f,
    )

    private fun sample(x: Float, t: Long, y: Float = 0.5f, confidence: Float = 0.9f) =
        HandSample(x, y, t, confidence)

    /** Feeds a horizontal swipe, one sample every [stepMs], and returns all emitted slashes. */
    private fun SlashDetector.swipe(xs: List<Float>, startMs: Long = 0L, stepMs: Long = 33L): List<SlashEvent> =
        xs.mapIndexedNotNull { i, x -> update(sample(x, startMs + i * stepMs)) }

    @Test
    fun `a still hand with jitter never slashes`() {
        val d = detector()
        val random = Random(7)
        val events = (0 until 300).mapNotNull { i ->
            val jitter = (random.nextFloat() - 0.5f) * 0.004f
            d.update(sample(0.5f + jitter, i * 33L, y = 0.5f - jitter))
        }
        assertTrue(events.isEmpty())
        assertEquals(SlashState.IDLE, d.state)
    }

    @Test
    fun `a fast swipe slashes from where the fast run began`() {
        val d = detector()
        val events = d.swipe(listOf(0.1f, 0.2f, 0.3f, 0.4f, 0.5f))
        assertEquals(3, events.size)
        assertEquals(Vec2(36f, 320f), events[0].from)
        assertEquals(108f, events[0].to.x, eps)
        assertEquals(events[0].to, events[1].from)
        assertEquals(180f, events.last().to.x, eps)
        assertEquals(SlashState.SLASHING, d.state)
    }

    @Test
    fun `a target between two samples is still hit`() {
        val d = detector()
        val events = d.swipe(listOf(0.1f, 0.4f, 0.7f))
        val target = Vec2(0.25f * 360f, 320f)
        assertEquals(1, events.size)
        assertTrue(Geometry.segmentIntersectsCircle(events[0].from, events[0].to, target, 12f))
    }

    @Test
    fun `one fast step alone does not slash`() {
        val d = detector()
        val events = d.swipe(listOf(0.1f, 0.3f, 0.31f, 0.32f))
        assertTrue(events.isEmpty())
    }

    @Test
    fun `slowing down starts a cooldown that blocks a new slash`() {
        val d = detector()
        d.swipe(listOf(0.1f, 0.2f, 0.3f))
        assertNull(d.update(sample(0.305f, 66 + 33)))
        assertEquals(SlashState.COOLDOWN, d.state)
        // Fast again while cooling down (cooldown ends at 99 + 80 = 179).
        assertNull(d.update(sample(0.4f, 132)))
        assertNull(d.update(sample(0.5f, 165)))
        // Cooldown over: a new run needs two fast steps again.
        assertNull(d.update(sample(0.6f, 198)))
        assertNotNull(d.update(sample(0.7f, 231)))
    }

    @Test
    fun `a repeated sample is ignored without resetting`() {
        val d = detector()
        assertNull(d.update(sample(0.1f, 0)))
        assertNull(d.update(sample(0.2f, 33)))
        assertNull(d.update(sample(0.2f, 33)))
        val event = d.update(sample(0.3f, 66))
        assertNotNull(event)
        assertEquals(36f, event!!.from.x, eps)
    }

    @Test
    fun `losing the hand resets`() {
        val d = detector()
        d.swipe(listOf(0.1f, 0.2f, 0.3f))
        assertNull(d.update(null))
        assertEquals(SlashState.IDLE, d.state)
        // The next sample only becomes the new starting point.
        assertNull(d.update(sample(0.9f, 99)))
        assertNull(d.update(sample(0.8f, 132)))
    }

    @Test
    fun `low confidence resets`() {
        val d = detector()
        assertNull(d.update(sample(0.1f, 0)))
        assertNull(d.update(sample(0.2f, 33)))
        assertNull(d.update(sample(0.3f, 66, confidence = 0.3f)))
        assertEquals(SlashState.IDLE, d.state)
        assertNull(d.update(sample(0.4f, 99)))
        assertNull(d.update(sample(0.5f, 132)))
        assertNotNull(d.update(sample(0.6f, 165)))
    }

    @Test
    fun `a long gap does not count as a fast step`() {
        val d = detector()
        assertNull(d.update(sample(0.1f, 0)))
        assertNull(d.update(sample(0.2f, 33)))
        assertNull(d.update(sample(0.9f, 33 + 151)))
        assertEquals(SlashState.IDLE, d.state)
    }

    @Test
    fun `time going backwards resets`() {
        val d = detector()
        assertNull(d.update(sample(0.1f, 100)))
        assertNull(d.update(sample(0.2f, 133)))
        assertNull(d.update(sample(0.3f, 50)))
        assertNull(d.update(sample(0.4f, 83)))
        assertNotNull(d.update(sample(0.5f, 116)))
    }

    @Test
    fun `vertical speed uses play-area widths`() {
        val d = detector()
        // 0.05 of the height is 32 px, 0.089 widths per step: about 2.7 widths per second.
        assertNull(d.update(sample(0.5f, 0, y = 0.2f)))
        assertNull(d.update(sample(0.5f, 33, y = 0.25f)))
        val event = d.update(sample(0.5f, 66, y = 0.3f))
        assertNotNull(event)
        assertEquals(2.69f, event!!.speed, 0.01f)
    }

    @Test
    fun `slashes carry increasing ids and the hand source`() {
        val d = detector()
        val events = d.swipe(listOf(0.1f, 0.2f, 0.3f, 0.4f))
        assertEquals(listOf(1L, 2L), events.map { it.id })
        assertTrue(events.all { it.source == SlashSource.HAND })
    }

    @Test
    fun `rejects invalid settings`() {
        assertThrows<IllegalArgumentException> { SlashDetector(speedThreshold = 0f) }
        assertThrows<IllegalArgumentException> { SlashDetector(releaseRatio = 1.5f) }
        assertThrows<IllegalArgumentException> { SlashDetector(minSamples = 0) }
    }
}
