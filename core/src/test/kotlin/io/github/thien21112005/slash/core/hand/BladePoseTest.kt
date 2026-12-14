package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.Vec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BladePoseTest {
    private val eps = 1e-5f

    private val hand = List(21) { i ->
        when (i) {
            0 -> Vec2(0.5f, 0.9f)
            5 -> Vec2(0.4f, 0.6f)
            8 -> Vec2(0.35f, 0.3f)
            9 -> Vec2(0.5f, 0.55f)
            13 -> Vec2(0.6f, 0.6f)
            17 -> Vec2(0.7f, 0.65f)
            else -> Vec2(0f, 0f)
        }
    }

    @Test
    fun `tip is the index fingertip`() {
        val pose = BladePose.of { hand[it] }
        assertEquals(Vec2(0.35f, 0.3f), pose.tip)
    }

    @Test
    fun `grip is the palm center`() {
        val pose = BladePose.of { hand[it] }
        val palm = PalmCenter.of { hand[it] }
        assertEquals(palm.x, pose.grip.x, eps)
        assertEquals(palm.y, pose.grip.y, eps)
    }

    @Test
    fun `samples without a grip hold the blade at the tip`() {
        val s = HandSample(0.2f, 0.4f, 10L, 1f)
        assertEquals(0.2f, s.gripX)
        assertEquals(0.4f, s.gripY)
    }
}
