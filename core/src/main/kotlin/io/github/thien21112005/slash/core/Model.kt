package io.github.thien21112005.slash.core

/** Point or vector in game coordinates (logical pixels, see [GameConfig.WIDTH] x [GameConfig.HEIGHT]). */
data class Vec2(val x: Float, val y: Float)

/**
 * One hand position sample, normalized (0..1), already mirrored and smoothed. From a
 * hand feed it is relative to the camera image; in gameplay, relative to the play area.
 * ([x], [y]) is the blade tip, the point that slashes; ([gripX], [gripY]) is where the
 * blade is held, used only to point the blade.
 */
data class HandSample(
    val x: Float,
    val y: Float,
    /** Milliseconds from a monotonic clock (camera frame timestamp). */
    val timestampMs: Long,
    /** 0..1 */
    val confidence: Float,
    val gripX: Float = x,
    val gripY: Float = y,
)

enum class SlashSource { HAND, TOUCH }

/** One slash segment in game coordinates. */
data class SlashEvent(
    /** Monotonic id used to prevent counting the same hit twice. */
    val id: Long,
    val from: Vec2,
    val to: Vec2,
    /** Play-area widths per second. */
    val speed: Float,
    val timestampMs: Long,
    val source: SlashSource,
)

enum class TrackingStatus { OFF, LOADING, SEARCHING, TRACKING, LOW_CONFIDENCE, ERROR }

enum class InputMode { HAND, TOUCH }
