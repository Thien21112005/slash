package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.SlashSource
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityKind
import io.github.thien21112005.slash.core.entity.EntityState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CollisionSystemTest {
    private var nextSlashId = 0L

    private fun slash(fromX: Float, fromY: Float, toX: Float, toY: Float) =
        SlashEvent(++nextSlashId, Vec2(fromX, fromY), Vec2(toX, toY), speed = 3f, timestampMs = 0L, source = SlashSource.TOUCH)

    private fun bugAt(x: Float, y: Float, id: Long = 1) = Entity(id, EntityKind.BYTE_BUG, x, y, 0f, 0f)

    @Test
    fun `fast slash hits a target between two samples`() {
        val bug = bugAt(100f, 100f)
        val hits = CollisionSystem.process(slash(0f, 100f, 300f, 100f), listOf(bug))
        assertEquals(listOf(bug), hits)
        assertEquals(EntityState.HIT, bug.state)
        assertEquals(1f, bug.hitDirX)
        assertEquals(0f, bug.hitDirY)
    }

    @Test
    fun `a target is never counted twice`() {
        val bug = bugAt(100f, 100f)
        CollisionSystem.process(slash(0f, 100f, 300f, 100f), listOf(bug))
        val second = CollisionSystem.process(slash(300f, 100f, 0f, 100f), listOf(bug))
        assertTrue(second.isEmpty())
    }

    @Test
    fun `misses targets away from the segment`() {
        val bug = bugAt(100f, 200f)
        assertTrue(CollisionSystem.process(slash(0f, 100f, 300f, 100f), listOf(bug)).isEmpty())
        assertEquals(EntityState.ACTIVE, bug.state)
    }

    @Test
    fun `one slash can hit several targets`() {
        val a = bugAt(50f, 100f, id = 1)
        val b = bugAt(150f, 100f, id = 2)
        val c = bugAt(150f, 300f, id = 3)
        val hits = CollisionSystem.process(slash(0f, 100f, 300f, 100f), listOf(a, b, c))
        assertEquals(listOf(a, b), hits)
    }

    @Test
    fun `zero length slash only hits what it sits on`() {
        val bug = bugAt(100f, 100f)
        assertEquals(1, CollisionSystem.process(slash(105f, 100f, 105f, 100f), listOf(bug)).size)
        assertEquals(0f, bug.hitDirX)
    }
}
