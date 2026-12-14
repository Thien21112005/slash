package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.R
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Vec2

/**
 * Shows where the game thinks the hand is (an animated reticle) and the tracking status on
 * the bottom row, between the camera buttons and pause. Nothing is drawn while the camera is off.
 */
class HandCursorRenderer(context: Context, private val sprites: Sprites) {

    private val statusLabels = mapOf(
        TrackingStatus.LOADING to context.getString(R.string.tracking_loading),
        TrackingStatus.SEARCHING to context.getString(R.string.tracking_searching),
        TrackingStatus.TRACKING to context.getString(R.string.tracking_found),
        TrackingStatus.LOW_CONFIDENCE to context.getString(R.string.tracking_low_confidence),
        TrackingStatus.ERROR to context.getString(R.string.tracking_error),
    )

    private val spritePaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val statusPaint = PixelFont.paint(context, Palette.GREY, align = Paint.Align.CENTER)

    /** [cursor] is the eased hand position in play-area units (0..1), or null. */
    fun draw(canvas: Canvas, status: TrackingStatus, cursor: Vec2?, nowMs: Long) {
        if (status == TrackingStatus.OFF) return
        if (cursor != null) {
            val tag = if (status == TrackingStatus.LOW_CONFIDENCE) "weak" else "track"
            sprites.cursor.drawTag(
                canvas, tag, nowMs,
                cursor.x * GameConfig.WIDTH, cursor.y * GameConfig.HEIGHT,
                spritePaint, scale = CURSOR_SCALE,
            )
        }
        val label = statusLabels[status] ?: return
        statusPaint.color = statusColor(status)
        canvas.drawText(label, STATUS_X, GameConfig.HEIGHT - STATUS_BOTTOM, statusPaint)
    }

    private fun statusColor(status: TrackingStatus): Int = when (status) {
        TrackingStatus.TRACKING -> Palette.CYAN
        TrackingStatus.LOW_CONFIDENCE -> Palette.SPARK
        TrackingStatus.ERROR -> Palette.HAZARD
        else -> Palette.GREY
    }

    private companion object {
        const val CURSOR_SCALE = 2f

        /** Middle of the free space between the lens button and pause. */
        const val STATUS_X = (HudButtons.MARGIN * 2 + HudButtons.SIZE * 2 + HudButtons.GAP + GameConfig.WIDTH - HudButtons.MARGIN - HudButtons.SIZE) / 2f
        const val STATUS_BOTTOM = 20f
    }
}
