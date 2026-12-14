package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.GameConfig.Spawn
import io.github.thien21112005.slash.core.entity.EntityKind
import io.github.thien21112005.slash.core.entity.EntityState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class SpawnDirectorTest {
    private fun director(seed: Int = 42): SpawnDirector {
        var id = 0L
        return SpawnDirector(Random(seed)) { ++id }
    }

    @Test
    fun `spawns once per interval`() {
        val d = director()
        assertEquals(0, d.update(Spawn.INTERVAL_SEC * 0.5f, activeCount = 0).size)
        assertEquals(1, d.update(Spawn.INTERVAL_SEC * 0.6f, activeCount = 0).size)
        assertEquals(0, d.update(Spawn.INTERVAL_SEC * 0.5f, activeCount = 0).size)
    }

    @Test
    fun `respects the entity cap`() {
        val d = director()
        assertEquals(0, d.update(Spawn.INTERVAL_SEC, activeCount = GameConfig.Caps.MAX_ENTITIES).size)
    }

    @Test
    fun `same seed gives the same launches`() {
        val a = director(7).launch(EntityKind.BYTE_BUG)
        val b = director(7).launch(EntityKind.BYTE_BUG)
        assertEquals(a.x, b.x)
        assertEquals(a.vx, b.vx)
        assertEquals(a.vy, b.vy)
    }

    @Test
    fun `arcs peak inside the configured band and stay on screen horizontally`() {
        val d = director(1)
        val height = GameConfig.HEIGHT
        repeat(300) { i ->
            val e = d.launch(EntityKind.entries[i % EntityKind.entries.size])
            var minY = e.y
            val dt = 1f / 120f
            while (e.state == EntityState.ACTIVE) {
                e.update(dt, Spawn.GRAVITY)
                if (e.y < minY) minY = e.y
                if (e.y < height) {
                    assertTrue(e.x in 0f..GameConfig.WIDTH.toFloat(), "x=${e.x} left the screen")
                }
            }
            // Allow one integration step of tolerance.
            assertTrue(minY >= height * Spawn.PEAK_Y_MIN - 3f, "peak $minY too high")
            assertTrue(minY <= height * Spawn.PEAK_Y_MAX + 3f, "peak $minY too low")
            assertTrue(e.missed)
        }
    }

    @Test
    fun `kinds appear at roughly the configured rates`() {
        val d = director(3)
        val counts = HashMap<EntityKind, Int>()
        val total = 3000
        repeat(total) {
            val kind = d.update(Spawn.INTERVAL_SEC, activeCount = 0).single().kind
            counts[kind] = (counts[kind] ?: 0) + 1
        }
        val bombRate = (counts[EntityKind.CORRUPTED_BOMB] ?: 0).toFloat() / total
        val coreRate = (counts[EntityKind.DATA_CORE] ?: 0).toFloat() / total
        assertTrue(bombRate in (Spawn.BOMB_CHANCE - 0.04f)..(Spawn.BOMB_CHANCE + 0.04f), "bomb rate $bombRate")
        assertTrue(coreRate in (Spawn.DATA_CORE_CHANCE - 0.04f)..(Spawn.DATA_CORE_CHANCE + 0.04f), "core rate $coreRate")
    }

    @Test
    fun `data cores fly slower than byte bugs`() {
        val core = director(5).launch(EntityKind.DATA_CORE)
        val bug = director(5).launch(EntityKind.BYTE_BUG)
        assertTrue(-core.vy < -bug.vy, "core ${core.vy} bug ${bug.vy}")
    }
}
