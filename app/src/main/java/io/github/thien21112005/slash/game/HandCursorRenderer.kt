package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import io.github.thien21112005.slash.R
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.TrackingStatus

/**
 * Shows where the game thinks the hand is (a reticle) and the tracking status, centered at
 * the bottom between the camera toggle and the preview. Nothing is drawn while the camera is off.
 */
class HandCursorRenderer(context: Context) {

    private val statusPrefix = context.getString(R.string.hud_camera)
    private val statusLabels = mapOf(
        TrackingStatus.LOADING to context.getString(R.string.tracking_loading),
        TrackingStatus.SEARCHING to context.getString(R.string.tracking_searching),
        TrackingStatus.TRACKING to context.getString(R.string.tracking_found),
        TrackingStatus.LOW_CONFIDENCE to context.getString(R.string.tracking_low_confidence),
        TrackingStatus.ERROR to context.getString(R.string.tracking_error),
    )

    private val reticle = PixelSprite(
        listOf(
            "..ccc..",
            ".c...c.",
            "c.....c",
            "c..w..c",
            "c.....c",
            ".c...c.",
            "..ccc..",
        ),
        mapOf('c' to Palette.CYAN, 'w' to Palette.WHITE),
    )
    private val reticlePaint = Paint().apply { isAntiAlias = false }

    private val statusPaint = Paint().apply {
        textSize = 10f
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        isAntiAlias = false
    }

    /** [cursor] is the eased hand position in play-area units (0..1), or null. */
    fun draw(canvas: Canvas, status: TrackingStatus, cursor: Vec2?) {
        if (status == TrackingStatus.OFF) return
        if (cursor != null) {
            val blurry = status == TrackingStatus.LOW_CONFIDENCE
            reticle.draw(
                canvas,
                cursor.x * GameConfig.WIDTH,
                cursor.y * GameConfig.HEIGHT,
                reticlePaint,
                tint = if (blurry) Palette.GREY else null,
                alpha = if (blurry) BLURRY_ALPHA else 255,
            )
        }
        val label = statusLabels[status] ?: return
        statusPaint.color = statusColor(status)
        canvas.drawText(
            "$statusPrefix: $label",
            GameConfig.WIDTH / 2f,
            GameConfig.HEIGHT - STATUS_BOTTOM,
            statusPaint,
        )
    }

    private fun statusColor(status: TrackingStatus): Int = when (status) {
        TrackingStatus.TRACKING -> Palette.CYAN
        TrackingStatus.LOW_CONFIDENCE -> Palette.SPARK
        TrackingStatus.ERROR -> Palette.HAZARD
        else -> Palette.GREY
    }

    private companion object {
        const val BLURRY_ALPHA = 160
        const val STATUS_BOTTOM = 8f
    }
}
