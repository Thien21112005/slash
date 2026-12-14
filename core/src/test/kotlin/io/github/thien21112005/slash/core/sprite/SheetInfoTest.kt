package io.github.thien21112005.slash.core.sprite

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SheetInfoTest {
    // fly: 3 frames of 100 ms; destroy: 2 frames of 50 and 150 ms.
    private val info = SheetInfo(
        listOf(
            SheetFrame(0, 0, 32, 32, 100), SheetFrame(32, 0, 32, 32, 100), SheetFrame(64, 0, 32, 32, 100),
            SheetFrame(96, 0, 32, 32, 50), SheetFrame(128, 0, 32, 32, 150),
        ),
        mapOf("fly" to 0..2, "destroy" to 3..4),
    )

    @Test
    fun `picks frames by elapsed time`() {
        assertEquals(0, info.frameIndex("fly", 0))
        assertEquals(0, info.frameIndex("fly", 99))
        assertEquals(1, info.frameIndex("fly", 100))
        assertEquals(2, info.frameIndex("fly", 299))
    }

    @Test
    fun `looping tags wrap around`() {
        assertEquals(0, info.frameIndex("fly", 300))
        assertEquals(1, info.frameIndex("fly", 3 * 300 + 150))
    }

    @Test
    fun `one-shot tags hold their last frame`() {
        assertEquals(3, info.frameIndex("destroy", 10, loop = false))
        assertEquals(4, info.frameIndex("destroy", 60, loop = false))
        assertEquals(4, info.frameIndex("destroy", 5000, loop = false))
        assertFalse(info.isFinished("destroy", 199))
        assertTrue(info.isFinished("destroy", 200))
    }

    @Test
    fun `negative time shows the first frame`() {
        assertEquals(3, info.frameIndex("destroy", -20, loop = false))
    }

    @Test
    fun `reports tags and durations`() {
        assertEquals(setOf("fly", "destroy"), info.tagNames)
        assertEquals(300, info.durationMs("fly"))
        assertTrue(info.hasTag("destroy"))
        assertFalse(info.hasTag("idle"))
    }

    @Test
    fun `rejects bad sheets`() {
        val frame = SheetFrame(0, 0, 8, 8, 100)
        assertThrows<IllegalArgumentException> { SheetInfo(emptyList(), emptyMap()) }
        assertThrows<IllegalArgumentException> { SheetInfo(listOf(frame), mapOf("x" to 0..1)) }
        assertThrows<IllegalArgumentException> { SheetInfo(listOf(frame.copy(durationMs = 0)), emptyMap()) }
    }
}
