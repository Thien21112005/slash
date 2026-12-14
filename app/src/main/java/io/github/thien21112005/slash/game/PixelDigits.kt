package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint

/**
 * Draws numbers such as `+25` or `x3` with a hand-drawn digit sheet (`digits` or
 * `digits-big`). Each color is a tag holding the glyphs "0123456789+x" in order.
 */
class PixelDigits(private val sheet: SpriteSheet, private val advance: Float) {

    enum class Color(val tag: String) { GOLD("gold"), ICE("ice"), PINK("pink") }

    enum class Align { LEFT, CENTER, RIGHT }

    private val firstFrame = Color.entries.associateWith { sheet.info.frameIndex(it.tag, 0, loop = false) }

    /** Width of [text] in game pixels at [scale]. */
    fun width(text: String, scale: Int = 1): Float = text.length * advance * scale

    /** Draws [text] with its vertical center on [y]; unknown characters leave a gap. */
    fun draw(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        color: Color,
        paint: Paint,
        align: Align = Align.CENTER,
        alpha: Int = 255,
        scale: Int = 1,
    ) {
        val step = advance * scale
        var left = when (align) {
            Align.LEFT -> x
            Align.CENTER -> x - width(text, scale) / 2f
            Align.RIGHT -> x - width(text, scale)
        }
        val first = firstFrame.getValue(color)
        for (ch in text) {
            val glyph = GLYPHS.indexOf(ch)
            if (glyph >= 0) {
                sheet.draw(canvas, first + glyph, left + step / 2f, y, paint, alpha = alpha, scale = scale.toFloat())
            }
            left += step
        }
    }

    private companion object {
        const val GLYPHS = "0123456789+x"
    }
}
