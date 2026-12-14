package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.GameConfig.Spawn
import io.github.thien21112005.slash.core.Geometry.lerp
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityKind
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Launches entities from below the screen on projectile arcs (doc/PLAN.md section 4.6).
 * [random] is injected so tests are repeatable.
 */
class SpawnDirector(
    private val random: Random,
    private val nextId: () -> Long,
) {
    private var timer = 0f

    fun reset() {
        timer = 0f
    }

    /** Advances time and returns the entities to add this tick. */
    fun update(dt: Float, activeCount: Int): List<Entity> {
        timer += dt
        if (timer < Spawn.INTERVAL_SEC) return emptyList()
        timer -= Spawn.INTERVAL_SEC
        if (activeCount >= GameConfig.Caps.MAX_ENTITIES) return emptyList()
        return listOf(launch(pickKind(random.nextFloat())))
    }

    private fun pickKind(roll: Float): EntityKind = when {
        roll < Spawn.BOMB_CHANCE -> EntityKind.CORRUPTED_BOMB
        roll < Spawn.BOMB_CHANCE + Spawn.DATA_CORE_CHANCE -> EntityKind.DATA_CORE
        else -> EntityKind.BYTE_BUG
    }

    fun launch(kind: EntityKind): Entity {
        val width = GameConfig.WIDTH.toFloat()
        val height = GameConfig.HEIGHT.toFloat()
        val x = width * lerp(Spawn.LAUNCH_X_MIN, Spawn.LAUNCH_X_MAX, random.nextFloat())
        val y = height + kind.radius
        val peakY = height * lerp(Spawn.PEAK_Y_MIN, Spawn.PEAK_Y_MAX, random.nextFloat())

        // v^2 = 2 g h gives the launch speed that just reaches peakY.
        val gravity = Spawn.GRAVITY * kind.gravityScale
        val vy = -sqrt(2f * gravity * (y - peakY))
        val timeToPeak = -vy / gravity
        val targetX = width * lerp(Spawn.TARGET_X_MIN, Spawn.TARGET_X_MAX, random.nextFloat())
        val vx = (targetX - x) / (2f * timeToPeak)

        return Entity(nextId(), kind, x, y, vx, vy)
    }
}
