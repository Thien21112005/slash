package io.github.thien21112005.slash.core.sprite

/** One frame of a sprite sheet: where it is in the sheet image and how long it shows. */
data class SheetFrame(val x: Int, val y: Int, val width: Int, val height: Int, val durationMs: Int)

/**
 * Frames and animation tags of a sprite sheet, as exported by Aseprite (JSON "array"
 * format: `frames[]` with `frame` and `duration`, `meta.frameTags[]` with `from`/`to`).
 * Picks the frame to show for a tag after some elapsed time.
 */
class SheetInfo(val frames: List<SheetFrame>, tags: Map<String, IntRange>) {

    private val tags: Map<String, IntRange> = tags.toMap()
    private val tagDurations: Map<String, Int>

    init {
        require(frames.isNotEmpty()) { "A sheet needs at least one frame" }
        require(frames.all { it.durationMs > 0 }) { "Frame durations must be positive" }
        for ((name, range) in this.tags) {
            require(!range.isEmpty() && range.first >= 0 && range.last < frames.size) { "Tag $name is out of range" }
        }
        tagDurations = this.tags.mapValues { (_, range) -> range.sumOf { frames[it].durationMs } }
    }

    val tagNames: Set<String> get() = tags.keys

    fun hasTag(tag: String): Boolean = tag in tags

    /** Total length of one pass through [tag], in milliseconds. */
    fun durationMs(tag: String): Int = tagDurations[tag] ?: error("No tag $tag")

    /**
     * Index (into [frames]) of the frame to show [elapsedMs] after [tag] started. Looping
     * tags wrap around; others hold their last frame.
     */
    fun frameIndex(tag: String, elapsedMs: Long, loop: Boolean = true): Int {
        val range = tags[tag] ?: error("No tag $tag")
        val total = tagDurations.getValue(tag)
        var t = elapsedMs.coerceAtLeast(0L)
        if (loop) t %= total else if (t >= total) return range.last
        for (index in range) {
            t -= frames[index].durationMs
            if (t < 0) return index
        }
        return range.last
    }

    /** True once a non-looping pass of [tag] has fully played. */
    fun isFinished(tag: String, elapsedMs: Long): Boolean = elapsedMs >= durationMs(tag)
}
