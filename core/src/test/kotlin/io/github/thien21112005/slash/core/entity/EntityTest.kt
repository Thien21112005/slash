package io.github.thien21112005.slash.core.entity

import io.github.thien21112005.slash.core.GameConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntityTest {
    private fun bug(y: Float = 100f, vy: Float = 0f) =
        Entity(id = 1, kind = EntityKind.BYTE_BUG, x = 100f, y = y, vx = 0f, vy = vy)

    @Test
    fun `starts active`() {
        assertEquals(EntityState.ACTIVE, bug().state)
    }

    @Test
    fun `moves with velocity and gravity`() {
        val e = Entity(1, EntityKind.BYTE_BUG, x = 0f, y = 0f, vx = 10f, vy = -20f)
        e.update(dt = 1f, gravity = 5f)
        assertEquals(10f, e.x)
        assertEquals(-15f, e.y) // vy becomes -15 before integrating position
    }

    @Test
    fun `can be hit only once`() {
        val e = bug()
        assertTrue(e.hit(1f, 0f))
        assertFalse(e.hit(1f, 0f))
        assertEquals(EntityState.HIT, e.state)
        assertEquals(1f, e.hitDirX)
    }

    @Test
    fun `hit entity finishes after the linger time`() {
        val e = bug()
        e.hit(0f, 1f)
        e.update(GameConfig.Entities.HIT_LINGER_SEC / 2, gravity = 0f)
        assertEquals(EntityState.HIT, e.state)
        e.update(GameConfig.Entities.HIT_LINGER_SEC, gravity = 0f)
        assertEquals(EntityState.DONE, e.state)
        assertFalse(e.missed)
    }

    @Test
    fun `hit entity slows down and ignores gravity`() {
        val e = bug(y = 300f, vy = -200f)
        e.hit(1f, 0f)
        assertEquals(-200f * GameConfig.Entities.HIT_SPEED_KEEP, e.vy)
        e.update(0.1f, gravity = 1000f)
        assertEquals(-200f * GameConfig.Entities.HIT_SPEED_KEEP, e.vy)
    }

    @Test
    fun `falling below the screen counts as missed`() {
        val e = bug(y = GameConfig.HEIGHT + 20f, vy = 10f)
        e.update(0.01f, gravity = 0f)
        assertEquals(EntityState.DONE, e.state)
        assertTrue(e.missed)
    }

    @Test
    fun `rising from below the screen is not missed`() {
        val e = bug(y = GameConfig.HEIGHT + 20f, vy = -100f)
        e.update(0.01f, gravity = 0f)
        assertEquals(EntityState.ACTIVE, e.state)
    }

    @Test
    fun `done entities no longer move or get hit`() {
        val e = bug(y = GameConfig.HEIGHT + 20f, vy = 10f)
        e.update(0.01f, gravity = 0f)
        val y = e.y
        e.update(1f, gravity = 100f)
        assertEquals(y, e.y)
        assertFalse(e.hit(1f, 0f))
    }
}
