package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityKind
import io.github.thien21112005.slash.core.entity.EntityState

/**
 * Draws entities from their Aseprite sheets. Active entities loop their `fly` tag, each
 * with its own phase so a crowd does not flap in sync. A hit entity plays `hit`, then
 * `destroy`; a bomb plays `hit`, then the explosion.
 */
class EntityRenderer(private val sprites: Sprites) {

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }

    private fun sheetOf(kind: EntityKind): SpriteSheet = when (kind) {
        EntityKind.BYTE_BUG -> sprites.byteBug
        EntityKind.DATA_CORE -> sprites.dataCore
        EntityKind.CORRUPTED_BOMB -> sprites.bomb
    }

    fun draw(canvas: Canvas, entities: List<Entity>) {
        for (entity in entities) {
            val sheet = sheetOf(entity.kind)
            val elapsed = (entity.stateTime * 1000f).toLong()
            when (entity.state) {
                EntityState.ACTIVE -> {
                    val phase = (entity.id * PHASE_STEP_MS) % sheet.info.durationMs(FLY)
                    sheet.drawTag(canvas, FLY, elapsed + phase, entity.x, entity.y, paint)
                }
                EntityState.HIT -> drawHit(canvas, entity, sheet, elapsed)
                EntityState.DONE -> Unit
            }
        }
    }

    private fun drawHit(canvas: Canvas, entity: Entity, sheet: SpriteSheet, elapsed: Long) {
        val flash = sheet.info.durationMs(HIT)
        if (elapsed < flash) {
            sheet.drawTag(canvas, HIT, elapsed, entity.x, entity.y, paint, loop = false)
            return
        }
        val after = elapsed - flash
        if (entity.kind.isHazard) {
            val boom = sprites.explosion
            if (!boom.info.isFinished(BOOM, after)) boom.drawTag(canvas, BOOM, after, entity.x, entity.y, paint, loop = false)
        } else if (!sheet.info.isFinished(DESTROY, after)) {
            sheet.drawTag(canvas, DESTROY, after, entity.x, entity.y, paint, loop = false)
        }
    }

    private companion object {
        const val FLY = "fly"
        const val HIT = "hit"
        const val DESTROY = "destroy"
        const val BOOM = "boom"
        const val PHASE_STEP_MS = 137L
    }
}
