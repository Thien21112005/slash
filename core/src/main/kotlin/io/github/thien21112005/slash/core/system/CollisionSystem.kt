package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.Geometry
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityState
import kotlin.math.sqrt

/**
 * Tests the whole slash segment against each hitbox (doc §06.7), so a fast swing still hits
 * a target lying between two samples. Hand and touch slashes share this code.
 */
object CollisionSystem {

    /** Hits every active entity the slash touches and returns the ones newly hit. */
    fun process(slash: SlashEvent, entities: List<Entity>): List<Entity> {
        val dx = slash.to.x - slash.from.x
        val dy = slash.to.y - slash.from.y
        val length = sqrt(dx * dx + dy * dy)
        val dirX = if (length > 0f) dx / length else 0f
        val dirY = if (length > 0f) dy / length else 0f

        val hits = ArrayList<Entity>(2)
        for (entity in entities) {
            if (entity.state != EntityState.ACTIVE) continue
            val touches = Geometry.segmentIntersectsCircle(slash.from, slash.to, Vec2(entity.x, entity.y), entity.radius)
            if (touches && entity.hit(dirX, dirY)) hits += entity
        }
        return hits
    }
}
