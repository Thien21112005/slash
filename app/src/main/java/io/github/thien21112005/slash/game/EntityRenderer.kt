package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityKind
import io.github.thien21112005.slash.core.entity.EntityState

/**
 * Draws entities with placeholder pixel art. A hit entity flashes white, then its two
 * halves split apart along the slash direction and fade out.
 */
class EntityRenderer {

    private val paint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val clip = Path()

    private val sprites: Map<EntityKind, PixelSprite> = mapOf(
        EntityKind.BYTE_BUG to PixelSprite(
            listOf(
                "..v......v..",
                "...v....v...",
                "..cccccccc..",
                ".cccccccccc.",
                "ccckkcckkccc",
                "ccckkcckkccc",
                "cccccccccccc",
                ".cccccccccc.",
                "v.v.v..v.v.v",
                "v..v....v..v",
            ),
            mapOf('c' to Palette.CYAN, 'k' to Palette.BG, 'v' to Palette.VIOLET),
        ),
        EntityKind.CORRUPTED_BOMB to PixelSprite(
            listOf(
                "........y.y.",
                ".......g.y..",
                "......g.....",
                "...oooooo...",
                "..oooooooo..",
                ".ookoooooko.",
                ".oookoookoo.",
                ".ooookkoooo.",
                ".oookoookoo.",
                ".ookoooooko.",
                "..oooooooo..",
                "...oooooo...",
            ),
            mapOf('o' to Palette.HAZARD, 'k' to Palette.BG, 'g' to Palette.GREY, 'y' to Palette.SPARK),
        ),
    )

    fun draw(canvas: Canvas, entities: List<Entity>) {
        for (entity in entities) {
            val sprite = sprites.getValue(entity.kind)
            when (entity.state) {
                EntityState.ACTIVE -> sprite.draw(canvas, entity.x, entity.y, paint)
                EntityState.HIT -> drawSliced(canvas, entity, sprite)
                EntityState.DONE -> Unit
            }
        }
    }

    private fun drawSliced(canvas: Canvas, entity: Entity, sprite: PixelSprite) {
        val t = (entity.stateTime / GameConfig.Entities.HIT_LINGER_SEC).coerceIn(0f, 1f)
        if (t < FLASH_FRACTION) {
            sprite.draw(canvas, entity.x, entity.y, paint, tint = Palette.WHITE)
            return
        }

        // Slash direction d and its normal n; a zero-length slash splits vertically.
        var dx = entity.hitDirX
        var dy = entity.hitDirY
        if (dx == 0f && dy == 0f) {
            dx = 1f
            dy = 0f
        }
        val nx = -dy
        val ny = dx
        val gap = SPLIT_DISTANCE * t
        val alpha = (255 * (1f - t)).toInt()

        for (side in intArrayOf(-1, 1)) {
            halfPlane(entity.x, entity.y, dx, dy, nx * side, ny * side)
            canvas.save()
            canvas.clipPath(clip)
            sprite.draw(canvas, entity.x + nx * side * gap, entity.y + ny * side * gap, paint, alpha = alpha)
            canvas.restore()
        }
    }

    /** Large quad covering the side of the line through (cx, cy) along d that n points to. */
    private fun halfPlane(cx: Float, cy: Float, dx: Float, dy: Float, nx: Float, ny: Float) {
        val l = CLIP_EXTENT
        clip.reset()
        clip.moveTo(cx - dx * l, cy - dy * l)
        clip.lineTo(cx + dx * l, cy + dy * l)
        clip.lineTo(cx + dx * l + nx * l, cy + dy * l + ny * l)
        clip.lineTo(cx - dx * l + nx * l, cy - dy * l + ny * l)
        clip.close()
    }

    private companion object {
        const val FLASH_FRACTION = 0.25f
        const val SPLIT_DISTANCE = 10f
        const val CLIP_EXTENT = 64f
    }
}
