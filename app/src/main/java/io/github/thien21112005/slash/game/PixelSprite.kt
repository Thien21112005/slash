package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.floor

/**
 * A tiny sprite described as text rows, one character per pixel ('.' = transparent),
 * drawn as solid rectangles so it stays crisp at any integer scale. Used for placeholder
 * art until the real sprite sheets arrive (doc §07.6).
 */
class PixelSprite(rows: List<String>, colors: Map<Char, Int>, private val pixel: Float = 2f) {

    val width: Float
    val height: Float

    private val colorOrder: IntArray
    private val rectsByColor: Array<FloatArray>

    init {
        require(rows.isNotEmpty() && rows.all { it.length == rows[0].length }) { "Rows must be non-empty and equal length" }
        width = rows[0].length * pixel
        height = rows.size * pixel

        val grouped = LinkedHashMap<Int, MutableList<Float>>()
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                if (ch == '.') return@forEachIndexed
                val color = colors[ch] ?: error("No color for '$ch'")
                grouped.getOrPut(color) { ArrayList() }.apply {
                    add(x * pixel)
                    add(y * pixel)
                }
            }
        }
        colorOrder = grouped.keys.toIntArray()
        rectsByColor = grouped.values.map { it.toFloatArray() }.toTypedArray()
    }

    /**
     * Draws the sprite centered on ([cx], [cy]), snapped to whole pixels.
     * [tint] replaces every color (for hit flashes); [alpha] is 0..255.
     */
    fun draw(canvas: Canvas, cx: Float, cy: Float, paint: Paint, tint: Int? = null, alpha: Int = 255) {
        val left = floor(cx - width / 2f)
        val top = floor(cy - height / 2f)
        for (i in colorOrder.indices) {
            paint.color = tint ?: colorOrder[i]
            paint.alpha = alpha
            val rects = rectsByColor[i]
            var j = 0
            while (j < rects.size) {
                val x = left + rects[j]
                val y = top + rects[j + 1]
                canvas.drawRect(x, y, x + pixel, y + pixel, paint)
                j += 2
            }
        }
    }
}
