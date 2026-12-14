package io.github.thien21112005.slash.hand

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.RateMeter
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.hand.HandCandidate
import io.github.thien21112005.slash.core.hand.HandFeed
import io.github.thien21112005.slash.core.hand.HandSelector
import io.github.thien21112005.slash.core.hand.OneEuroFilter
import io.github.thien21112005.slash.core.hand.TrackingStats
import io.github.thien21112005.slash.core.hand.BladePose
import io.github.thien21112005.slash.core.hand.PalmCenter
import io.github.thien21112005.slash.frame.FrameExchange
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/**
 * Converts each camera frame upright into [frames] (the game draws it as the background)
 * and runs MediaPipe Hand Landmarker in live stream mode on camera frames and publishes the
 * latest smoothed palm center for the game thread.
 *
 * Threads: frames and landmarker setup run on [analyzerExecutor]; results arrive on a
 * MediaPipe thread; [status] and [latestSample] may be read from any thread.
 * Landmarks never leave the device and are never logged.
 */
class HandTracker(
    context: Context,
    private val frames: FrameExchange,
) : HandFeed, CameraFrameSink {

    private val appContext = context.applicationContext
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "slash-hand").apply { isDaemon = true }
    }
    val analyzerExecutor: ExecutorService get() = executor

    @Volatile
    override var status: TrackingStatus = TrackingStatus.OFF
        private set

    private val sample = AtomicReference<HandSample?>(null)

    @Volatile
    override var stats: TrackingStats = TrackingStats.NONE
        private set

    /** Bumped on every [open] and [close]; results from an older session are dropped. */
    @Volatile
    private var session = 0

    // Owned by the executor thread.
    private var landmarker: HandLandmarker? = null
    private var lastTimestampMs = 0L
    private val converter = FrameConverter()

    // Owned by the MediaPipe result thread.
    // The fingertip (blade tip) and the palm (grip) are smoothed separately.
    private val tipSmoother = OneEuroFilter()
    private val gripSmoother = OneEuroFilter()
    private val selector = HandSelector()
    private var resultSession = -1
    private val resultRate = RateMeter()

    override fun latestSample(): HandSample? {
        val latest = sample.get() ?: return null
        val age = SystemClock.uptimeMillis() - latest.timestampMs
        return if (age > GameConfig.Tracking.STALE_AFTER_MS) null else latest
    }

    /** Loads the model in the background; frames arriving before it is ready are dropped. */
    fun open() {
        val current = ++session
        status = TrackingStatus.LOADING
        sample.set(null)
        stats = TrackingStats.NONE
        executor.execute {
            if (current != session) return@execute
            closeLandmarker()
            landmarker = createLandmarker(current)
            status = if (landmarker != null) TrackingStatus.SEARCHING else TrackingStatus.ERROR
        }
    }

    /** Stops tracking and frees the model. The tracker can be opened again. */
    fun close() {
        session++
        status = TrackingStatus.OFF
        sample.set(null)
        stats = TrackingStats.NONE
        frames.clear()
        if (!executor.isShutdown) executor.execute { closeLandmarker() }
    }

    /** Final teardown, when the activity is destroyed. */
    fun release() {
        close()
        executor.shutdown()
    }

    /** The camera could not start: show it as a tracking error. */
    fun onCameraError(e: Throwable) {
        fail("Camera unavailable", e)
    }

    override fun onFrame(image: ImageProxy, mirrored: Boolean) {
        image.use {
            // Stamp on arrival so measured latency includes the conversion below.
            // MediaPipe needs strictly increasing timestamps in live stream mode.
            val timestamp = maxOf(SystemClock.uptimeMillis(), lastTimestampMs + 1)
            lastTimestampMs = timestamp
            val upright = frames.beginWrite(converter.uprightWidth(image), converter.uprightHeight(image))
            converter.convert(image, mirrored, upright)
            val detector = landmarker
            if (detector != null) {
                try {
                    // MediaPipe copies the pixels here, before the frame is handed to the game.
                    detector.detectAsync(BitmapImageBuilder(upright).build(), timestamp)
                } catch (e: RuntimeException) {
                    fail("detectAsync failed", e)
                }
            }
            frames.publish()
        }
    }

    private fun createLandmarker(current: Int): HandLandmarker? {
        for (delegate in listOf(Delegate.GPU, Delegate.CPU)) {
            try {
                return HandLandmarker.createFromOptions(appContext, options(delegate, current))
            } catch (e: RuntimeException) {
                debugLog("Hand landmarker on $delegate unavailable", e)
            }
        }
        return null
    }

    private fun options(delegate: Delegate, current: Int): HandLandmarker.HandLandmarkerOptions =
        HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath(MODEL_ASSET)
                    .setDelegate(delegate)
                    .build(),
            )
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(GameConfig.Tracking.MAX_HANDS)
            .setMinHandDetectionConfidence(GameConfig.Tracking.MIN_DETECTION_CONFIDENCE)
            .setMinHandPresenceConfidence(GameConfig.Tracking.MIN_PRESENCE_CONFIDENCE)
            .setMinTrackingConfidence(GameConfig.Tracking.MIN_TRACKING_CONFIDENCE)
            .setResultListener { result: HandLandmarkerResult, _: MPImage -> onResult(result, current) }
            .setErrorListener { e -> fail("Hand landmarker error", e) }
            .build()

    private fun onResult(result: HandLandmarkerResult, current: Int) {
        if (current != session) return
        if (current != resultSession) {
            resultSession = current
            selector.reset()
            tipSmoother.reset()
            gripSmoother.reset()
            resultRate.reset()
        }
        // Frame timestamps come from the same clock, taken when the frame arrived.
        val now = SystemClock.uptimeMillis()
        stats = TrackingStats(resultRate.tick(now), now - result.timestampMs())
        val hands = result.landmarks()
        val complete = hands.withIndex().filter { it.value.size >= HAND_LANDMARKS }
        val candidates = complete.map { (i, landmarks) ->
            val palm = PalmCenter.of { j -> landmarks[j].let { Vec2(it.x(), it.y()) } }
            val score = result.handedness().getOrNull(i)?.firstOrNull()?.score() ?: 0f
            HandCandidate(palm, score)
        }
        val chosen = selector.select(candidates)
        if (chosen == null) {
            sample.set(null)
            status = TrackingStatus.SEARCHING
            return
        }
        val confidence = candidates[chosen].score
        // The palm picks and follows the hand; the index fingertip is what slashes.
        val pose = BladePose.of { j -> complete[chosen].value[j].let { Vec2(it.x(), it.y()) } }
        // Positions stay in the upright camera image; the game places them where it draws it.
        val time = result.timestampMs()
        val tip = tipSmoother.filter(pose.tip.x, pose.tip.y, time)
        val grip = gripSmoother.filter(pose.grip.x, pose.grip.y, time)
        sample.set(HandSample(tip.x, tip.y, time, confidence, grip.x, grip.y))
        status = if (confidence < GameConfig.Tracking.LOW_CONFIDENCE) {
            TrackingStatus.LOW_CONFIDENCE
        } else {
            TrackingStatus.TRACKING
        }
    }

    private fun closeLandmarker() {
        landmarker?.close()
        landmarker = null
    }

    private fun fail(message: String, e: Throwable) {
        debugLog(message, e)
        sample.set(null)
        status = TrackingStatus.ERROR
    }

    private fun debugLog(message: String, e: Throwable) {
        Log.w(TAG, message, e)
    }

    private companion object {
        const val TAG = "HandTracker"
        const val MODEL_ASSET = "hand_landmarker.task"
        const val HAND_LANDMARKS = 21
    }
}
