package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.BuildConfig
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.RateMeter
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.hand.CursorFollower
import io.github.thien21112005.slash.core.Viewport
import io.github.thien21112005.slash.core.hand.HandFeed
import io.github.thien21112005.slash.core.hand.NoHandFeed
import io.github.thien21112005.slash.core.hand.SlashDetector
import io.github.thien21112005.slash.core.system.Phase
import io.github.thien21112005.slash.frame.FrameExchange
import io.github.thien21112005.slash.input.InputCommand
import io.github.thien21112005.slash.input.InputQueue
import kotlin.math.hypot

/** What the game loop drives each frame. */
interface LoopTarget {
    fun update(dtSeconds: Float)
    fun draw(canvas: Canvas)
}

/**
 * The playing screen: applies queued input to the [GameWorld] and draws it.
 * [update] and [draw] run on the game loop thread only; input arrives through [input].
 */
class GameScreen(
    context: Context,
    private val input: InputQueue,
    private val buttons: HudButtons,
) : LoopTarget {

    private val world = GameWorld()
    private val renderer = GameRenderer(context, buttons)

    val viewport: Viewport? get() = renderer.viewport

    /** Set from the UI thread; read once per tick by the loop. */
    @Volatile
    var handFeed: HandFeed = NoHandFeed

    /** Upright camera frames to draw behind the game; set from the UI thread. */
    @Volatile
    var cameraFrames: FrameExchange? = null

    /** Set from the UI thread; called on the loop thread when a camera button is pressed. */
    @Volatile
    var cameraControls: CameraControls? = null

    private var camera: Bitmap? = null

    /** Seconds the world stays frozen after a big hit. */
    private var hitStopSec = 0f

    /** Multiplier last announced, so each step up shows the combo banner once. */
    private var shownMultiplier = 1

    // Hand state for this tick, read in update and reused by draw (same thread).
    private var handStatus = TrackingStatus.OFF
    private var hand: HandSample? = null
    private val slashDetector = SlashDetector()
    private val cursor = CursorFollower()

    private val debug: DebugReadout? = if (BuildConfig.DEBUG) DebugReadout() else null
    private val drawRate = RateMeter()

    fun onScreenSizeChanged(width: Int, height: Int) {
        renderer.onScreenSizeChanged(width, height)
    }

    /** Called when the loop has stopped (app in background): never resume mid-swing. */
    fun onLoopStopped() {
        world.pause()
        renderer.trail.clear()
        input.clear()
        slashDetector.reset()
    }

    override fun update(dtSeconds: Float) {
        val feed = handFeed
        handStatus = feed.status
        // A frame may still be published right after the camera stops: only draw while on.
        camera = if (handStatus == TrackingStatus.OFF) null else cameraFrames?.latest()
        val previous = hand
        hand = feed.latestSample()?.let(::toPlayArea)
        updateHandSlash(previous, hand)
        debug?.let { d ->
            d.inferenceFps = feed.stats.inferenceFps
            d.latencyMs = feed.stats.latencyMs
            d.handSpeed = slashDetector.lastSpeed
            d.speedThreshold = GameConfig.Slash.SPEED_THRESHOLD
            d.slashState = slashDetector.state
        }

        input.drain { command ->
            when (command) {
                is InputCommand.Slash -> slash(command.event)
                InputCommand.Tap -> if (world.phase == Phase.PAUSED) world.resume() else world.startOrRestart()
                is InputCommand.Press -> press(command.button)
            }
        }
        // Hit stop: the world and its effects freeze for a moment after a big hit.
        if (hitStopSec > 0f) {
            hitStopSec -= dtSeconds
        } else {
            world.update(dtSeconds)
            if (world.phase != Phase.PAUSED) renderer.effects.update(dtSeconds)
            for (entity in world.missedLastUpdate) renderer.effects.onMiss(entity.x)
        }
        val multiplier = world.combo.multiplier
        if (multiplier > shownMultiplier) renderer.effects.onComboUp(multiplier)
        shownMultiplier = multiplier
        buttons.cameraOn = handStatus != TrackingStatus.OFF
        buttons.runActive = world.run.isActive
        buttons.paused = world.phase == Phase.PAUSED
    }

    private fun press(button: HudButton) {
        when (button) {
            HudButton.PAUSE -> when (world.phase) {
                Phase.PLAYING, Phase.COUNTDOWN -> world.pause()
                Phase.PAUSED -> world.resume()
                else -> Unit
            }
            HudButton.CAMERA -> cameraControls?.toggleCamera()
            HudButton.SWITCH_LENS -> cameraControls?.switchLens()
        }
    }

    /**
     * The feed reports positions in the camera image; place them where that image is drawn,
     * so the blade sits on the hand seen on screen. No hand until a frame is shown.
     */
    private fun toPlayArea(sample: HandSample): HandSample? {
        val frame = camera ?: return null
        val vp = viewport ?: return null
        val fit = renderer.cameraFit(frame.width, frame.height) ?: return null
        val tip = fit.toPlayArea(sample.x, sample.y, vp)
        val grip = fit.toPlayArea(sample.gripX, sample.gripY, vp)
        return sample.copy(x = tip.x, y = tip.y, gripX = grip.x, gripY = grip.y)
    }

    /** Hand slashes go through the same path as touch slashes. */
    private fun updateHandSlash(previous: HandSample?, current: HandSample?) {
        if (current == null) {
            slashDetector.reset()
            return
        }
        // The camera is slower than the loop, so the same sample is often read twice.
        if (current.timestampMs == previous?.timestampMs) return
        slashDetector.update(current)?.let(::slash)
    }

    private fun slash(event: SlashEvent) {
        renderer.trail.add(event)
        renderer.blade.onSlash(event)
        val dx = event.to.x - event.from.x
        val dy = event.to.y - event.from.y
        val length = hypot(dx, dy)
        val dirX = if (length > 0f) dx / length else 1f
        val dirY = if (length > 0f) dy / length else 0f
        val hits = world.onSlash(event)
        for (hit in hits) renderer.effects.onHit(hit.entity, dirX, dirY, hit.score?.points)
        val best = hits.mapNotNull { it.score }.maxByOrNull { it.burst }
        if (hits.any { it.entity.kind.isHazard }) hitStopSec = maxOf(hitStopSec, BOMB_HIT_STOP_SEC)
        if (best != null && best.burst >= 2) {
            hitStopSec = maxOf(hitStopSec, MULTI_HIT_STOP_SEC)
            val last = hits.last { it.score != null }.entity
            renderer.effects.onMultiSlash(best.burst, last.x, last.y)
        }
    }

    override fun draw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        debug?.let { it.loopFps = drawRate.tick(now) }
        val shownTip = cursor.update(hand?.let { Vec2(it.x, it.y) }, now)
        val grip = hand?.let { Vec2(it.gripX, it.gripY) }
        renderer.draw(canvas, world, now, handStatus, shownTip, grip, debug, camera)
    }

    private companion object {
        const val MULTI_HIT_STOP_SEC = 0.045f
        const val BOMB_HIT_STOP_SEC = 0.08f
    }
}
