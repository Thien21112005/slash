package io.github.thien21112005.slash.core.entity

import io.github.thien21112005.slash.core.GameConfig

/**
 * Entity catalogue (doc §02.4). Radius is the hitbox in game pixels; [gravityScale]
 * below 1 gives a slower, floatier arc.
 */
enum class EntityKind(val radius: Float, val points: Int, val isHazard: Boolean, val gravityScale: Float = 1f) {
    // Radii fit the 48/64/48 px sprites; the bomb's is a little tight, to be fair.
    BYTE_BUG(radius = 18f, points = 10, isHazard = false),
    DATA_CORE(radius = 24f, points = 25, isHazard = false, gravityScale = 0.75f),
    CORRUPTED_BOMB(radius = 16f, points = 0, isHazard = true),
}

/**
 * Lifecycle (doc §09.4): ACTIVE -> HIT -> DONE when slashed, or ACTIVE -> DONE when it
 * falls off the bottom of the screen (missed). DONE entities are removed by the world.
 */
enum class EntityState { ACTIVE, HIT, DONE }

class Entity(
    val id: Long,
    val kind: EntityKind,
    x: Float,
    y: Float,
    vx: Float,
    vy: Float,
) {
    var x = x
        private set
    var y = y
        private set
    var vx = vx
        private set
    var vy = vy
        private set
    var state = EntityState.ACTIVE
        private set

    /** Seconds spent in the current state. */
    var stateTime = 0f
        private set

    /** True when the entity left the screen without being hit. */
    var missed = false
        private set

    /** Unit direction of the slash that hit this entity, for effects. */
    var hitDirX = 0f
        private set
    var hitDirY = 0f
        private set

    val radius: Float get() = kind.radius

    fun update(dt: Float, gravity: Float) {
        if (state == EntityState.DONE) return
        stateTime += dt
        // A hit entity drifts in place so its destroy animation stays readable.
        if (state == EntityState.ACTIVE) vy += gravity * kind.gravityScale * dt
        x += vx * dt
        y += vy * dt
        when (state) {
            EntityState.ACTIVE -> if (vy > 0f && y - radius > GameConfig.HEIGHT) {
                missed = true
                finish()
            }
            EntityState.HIT -> if (stateTime >= GameConfig.Entities.HIT_LINGER_SEC) finish()
            EntityState.DONE -> Unit
        }
    }

    /**
     * Marks the entity as hit by a slash moving along ([dirX], [dirY]).
     * Returns false when it was not active, so a hit is never counted twice.
     */
    fun hit(dirX: Float, dirY: Float): Boolean {
        if (state != EntityState.ACTIVE) return false
        state = EntityState.HIT
        stateTime = 0f
        hitDirX = dirX
        hitDirY = dirY
        vx *= GameConfig.Entities.HIT_SPEED_KEEP
        vy *= GameConfig.Entities.HIT_SPEED_KEEP
        return true
    }

    private fun finish() {
        state = EntityState.DONE
        stateTime = 0f
    }
}
