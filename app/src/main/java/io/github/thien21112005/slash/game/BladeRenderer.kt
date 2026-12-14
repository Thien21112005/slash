package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.R
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.SlashSource
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.sprite.Direction16
import kotlin.math.hypot

/**
 * The player's weapon. With the camera on, a large blade sits with its tip on the index
 * fingertip and points away from the palm. With touch, the blade follows the finger while it
 * slashes, pointing along the swipe, and fades out after the finger stops. Also shows the
 * tracking status on the bottom row while the camera is on.
 */
class BladeRenderer(context: Context, private val sprites: Sprites) {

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

    private var handDirection = -1

    // Touch blade: last finger position (game pixels), smoothed swipe direction, last move time.
    private var touchX = 0f
    private var touchY = 0f
    private var touchDirX = 0f
    private var touchDirY = -1f
    private var touchDirection = -1
    private var touchAtMs = Long.MIN_VALUE

    /** Moves the touch blade along a touch slash; hand slashes are ignored. */
    fun onSlash(event: SlashEvent) {
        if (event.source != SlashSource.TOUCH) return
        val dx = event.to.x - event.from.x
        val dy = event.to.y - event.from.y
        val length = hypot(dx, dy)
        if (length > 0f) {
            val fresh = event.timestampMs - touchAtMs > TOUCH_SHOW_MS
            val keep = if (fresh) 0f else DIRECTION_SMOOTHING
            touchDirX = touchDirX * keep + dx / length * (1f - keep)
            touchDirY = touchDirY * keep + dy / length * (1f - keep)
            if (fresh) touchDirection = -1
        }
        touchX = event.to.x
        touchY = event.to.y
        touchAtMs = event.timestampMs
    }

    /**
     * [tip] is the eased blade tip and [grip] the palm, both in play-area units (0..1), or
     * null without a hand.
     */
    fun draw(canvas: Canvas, status: TrackingStatus, tip: Vec2?, grip: Vec2?, nowMs: Long) {
        drawTouchBlade(canvas, nowMs)
        if (status == TrackingStatus.OFF) return
        if (tip != null && grip != null) {
            val tx = tip.x * GameConfig.WIDTH
            val ty = tip.y * GameConfig.HEIGHT
            val dx = tx - grip.x * GameConfig.WIDTH
            val dy = ty - grip.y * GameConfig.HEIGHT
            // A closed fist brings the fingertip onto the palm: keep the last direction then.
            if (hypot(dx, dy) >= MIN_POINTING_PX || handDirection < 0) {
                handDirection = if (dx == 0f && dy == 0f) 0 else Direction16.stable(dx, dy, handDirection)
            }
            val weak = status == TrackingStatus.LOW_CONFIDENCE
            drawBlade(canvas, handDirection, tx, ty, nowMs, weak, 255)
        }
        val label = statusLabels[status] ?: return
        statusPaint.color = statusColor(status)
        canvas.drawText(label, STATUS_X, GameConfig.HEIGHT - STATUS_BOTTOM, statusPaint)
    }

    private fun drawTouchBlade(canvas: Canvas, nowMs: Long) {
        val age = nowMs - touchAtMs
        if (touchAtMs == Long.MIN_VALUE || age > TOUCH_SHOW_MS) return
        touchDirection = Direction16.stable(touchDirX, touchDirY, touchDirection)
        val fadeStart = TOUCH_SHOW_MS - TOUCH_FADE_MS
        val alpha = if (age <= fadeStart) 255 else (255 * (TOUCH_SHOW_MS - age) / TOUCH_FADE_MS).toInt()
        drawBlade(canvas, touchDirection, touchX, touchY, nowMs, weak = false, alpha = alpha)
    }

    /** Draws direction [k] so that the blade tip lands on ([tipX], [tipY]). */
    private fun drawBlade(canvas: Canvas, k: Int, tipX: Float, tipY: Float, nowMs: Long, weak: Boolean, alpha: Int) {
        val cx = tipX - Direction16.unitX(k) * TIP_REACH
        val cy = tipY - Direction16.unitY(k) * TIP_REACH
        val tag = (if (weak) "w" else "d") + k.toString().padStart(2, '0')
        sprites.blade.drawTag(canvas, tag, nowMs, cx, cy, spritePaint, alpha = alpha)
    }

    private fun statusColor(status: TrackingStatus): Int = when (status) {
        TrackingStatus.TRACKING -> Palette.CYAN
        TrackingStatus.LOW_CONFIDENCE -> Palette.SPARK
        TrackingStatus.ERROR -> Palette.HAZARD
        else -> Palette.GREY
    }

    private companion object {
        /** Distance from the sprite center to the blade tip (tools/art/sprites/weapon.py). */
        const val TIP_REACH = 56f

        /** Fingertip closer than this to the palm (game pixels) does not turn the blade. */
        const val MIN_POINTING_PX = 10f

        const val TOUCH_SHOW_MS = 220L
        const val TOUCH_FADE_MS = 120L
        const val DIRECTION_SMOOTHING = 0.6f

        /** Middle of the free space between the lens button and pause. */
        const val STATUS_X = (HudButtons.MARGIN * 2 + HudButtons.SIZE * 2 + HudButtons.GAP + GameConfig.WIDTH - HudButtons.MARGIN - HudButtons.SIZE) / 2f
        const val STATUS_BOTTOM = 20f
    }
}
