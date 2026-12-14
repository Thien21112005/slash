package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.entity.EntityKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ScoreAndLivesTest {
    @Test
    fun `byte bug is worth ten points`() {
        val s = ScoreSystem()
        s.onTargetHit(EntityKind.BYTE_BUG)
        s.onTargetHit(EntityKind.BYTE_BUG)
        assertEquals(20, s.score)
    }

    @Test
    fun `data core is worth twenty five points`() {
        val s = ScoreSystem()
        s.onTargetHit(EntityKind.DATA_CORE)
        assertEquals(25, s.score)
    }

    @Test
    fun `hazards never add score or count as targets`() {
        val s = ScoreSystem()
        s.onTargetHit(EntityKind.CORRUPTED_BOMB)
        s.onTargetMissed(EntityKind.CORRUPTED_BOMB)
        assertEquals(0, s.score)
        assertEquals(0f, s.accuracy)
    }

    @Test
    fun `accuracy counts hit over seen regular targets`() {
        val s = ScoreSystem()
        repeat(3) { s.onTargetHit(EntityKind.BYTE_BUG) }
        s.onTargetMissed(EntityKind.BYTE_BUG)
        assertEquals(0.75f, s.accuracy)
    }

    @Test
    fun `score reset clears everything`() {
        val s = ScoreSystem()
        s.onTargetHit(EntityKind.BYTE_BUG)
        s.onTargetMissed(EntityKind.BYTE_BUG)
        s.reset()
        assertEquals(0, s.score)
        assertEquals(0, s.targetsHit)
        assertEquals(0, s.targetsMissed)
    }

    @Test
    fun `losing a life removes exactly one`() {
        val l = LivesSystem(3)
        assertFalse(l.loseLife())
        assertEquals(2, l.lives)
    }

    @Test
    fun `out after the last life and never negative`() {
        val l = LivesSystem(2)
        l.loseLife()
        assertTrue(l.loseLife())
        assertTrue(l.loseLife())
        assertEquals(0, l.lives)
        l.reset()
        assertEquals(2, l.lives)
        assertFalse(l.isOut)
    }

    @Test
    fun `rejects non-positive starting lives`() {
        assertThrows<IllegalArgumentException> { LivesSystem(0) }
    }
}
