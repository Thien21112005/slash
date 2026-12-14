package io.github.thien21112005.slash.core

/**
 * Events per second from event timestamps, smoothed with an exponential moving average
 * so a debug readout stays legible. Not thread-safe.
 */
class RateMeter(private val alpha: Float = 0.1f) {
    init {
        require(alpha > 0f && alpha <= 1f) { "Alpha must be in (0, 1]" }
    }

    /** Current rate in events per second; 0 until two events were seen. */
    var perSecond: Float = 0f
        private set

    private var lastMs = 0L
    private var hasLast = false

    fun tick(timestampMs: Long): Float {
        if (hasLast) {
            val dt = timestampMs - lastMs
            if (dt <= 0L) return perSecond
            val instant = 1000f / dt
            perSecond = if (perSecond == 0f) instant else alpha * instant + (1f - alpha) * perSecond
        }
        lastMs = timestampMs
        hasLast = true
        return perSecond
    }

    fun reset() {
        perSecond = 0f
        hasLast = false
    }
}
