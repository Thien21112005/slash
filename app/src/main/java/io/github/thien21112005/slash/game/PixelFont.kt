package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface

/**
 * VT323 (SIL Open Font License, see assets/fonts/VT323-OFL.txt): a terminal pixel font that
 * covers Vietnamese. Its glyphs sit on a 40-unit grid in a 1000-unit em, so at [SMALL] one
 * font pixel is one game pixel and at [LARGE] two; other sizes blur the pixel grid.
 */
object PixelFont {
    const val SMALL = 25f
    const val LARGE = 50f

    @Volatile
    private var cached: Typeface? = null

    fun typeface(context: Context): Typeface =
        cached ?: Typeface.createFromAsset(context.assets, "fonts/VT323-Regular.ttf").also { cached = it }

    /** A crisp (not anti-aliased) text paint. */
    fun paint(context: Context, color: Int, size: Float = SMALL, align: Paint.Align = Paint.Align.LEFT) =
        Paint().apply {
            typeface = typeface(context)
            this.color = color
            textSize = size
            textAlign = align
            isAntiAlias = false
        }
}
