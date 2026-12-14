package io.github.thien21112005.slash.input

import android.view.MotionEvent
import android.view.View
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.SlashSource
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.Viewport
import io.github.thien21112005.slash.game.HudButtons
import kotlin.math.sqrt

/**
 * Touch fallback (doc §03.3): turns a finger drag into [SlashEvent] segments in game
 * coordinates, and a short touch without movement into a [InputCommand.Tap]. A touch that
 * starts on a HUD button only presses that button, so it never slashes.
 * Only the first finger is tracked. Runs on the UI thread.
 */
class TouchSlashInput(
    private val queue: InputQueue,
    private val buttons: HudButtons,
    private val viewport: () -> Viewport?,
) : View.OnTouchListener {

    private var nextSlashId = 1L
    private var tracking = false
    private var movedPastSlop = false
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var lastTimeMs = 0L

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val vp = viewport() ?: return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val p = vp.toGame(event.x, event.y)
                buttons.pressed = buttons.at(p)
                if (buttons.pressed != null) {
                    tracking = false
                    return true
                }
                tracking = true
                movedPastSlop = false
                downX = p.x
                downY = p.y
                lastX = p.x
                lastY = p.y
                lastTimeMs = event.eventTime
            }
            MotionEvent.ACTION_MOVE -> if (buttons.pressed != null) {
                // Sliding off a button cancels it, as with system buttons.
                if (buttons.at(vp.toGame(event.x, event.y)) != buttons.pressed) buttons.pressed = null
            } else if (tracking) {
                // Batched intermediate points keep fast swipes accurate.
                for (i in 0 until event.historySize) {
                    segmentTo(vp.toGame(event.getHistoricalX(i), event.getHistoricalY(i)), event.getHistoricalEventTime(i))
                }
                segmentTo(vp.toGame(event.x, event.y), event.eventTime)
            }
            MotionEvent.ACTION_UP -> if (buttons.pressed != null) {
                val button = buttons.pressed
                buttons.pressed = null
                if (button != null && buttons.at(vp.toGame(event.x, event.y)) == button) {
                    queue.offer(InputCommand.Press(button))
                    view.performClick()
                }
            } else if (tracking) {
                segmentTo(vp.toGame(event.x, event.y), event.eventTime)
                tracking = false
                if (!movedPastSlop) {
                    queue.offer(InputCommand.Tap)
                    view.performClick()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                tracking = false
                buttons.pressed = null
            }
        }
        return true
    }

    private fun segmentTo(p: Vec2, timeMs: Long) {
        val dx = p.x - lastX
        val dy = p.y - lastY
        val distSq = dx * dx + dy * dy
        if (distSq < GameConfig.Touch.MIN_SEGMENT * GameConfig.Touch.MIN_SEGMENT) return

        if (!movedPastSlop) {
            val fx = p.x - downX
            val fy = p.y - downY
            movedPastSlop = fx * fx + fy * fy > GameConfig.Touch.TAP_SLOP * GameConfig.Touch.TAP_SLOP
        }

        val dtSec = (timeMs - lastTimeMs).coerceAtLeast(1L) / 1000f
        val speed = sqrt(distSq) / GameConfig.WIDTH / dtSec
        queue.offer(
            InputCommand.Slash(
                SlashEvent(nextSlashId++, Vec2(lastX, lastY), p, speed, timeMs, SlashSource.TOUCH),
            ),
        )
        lastX = p.x
        lastY = p.y
        lastTimeMs = timeMs
    }
}
