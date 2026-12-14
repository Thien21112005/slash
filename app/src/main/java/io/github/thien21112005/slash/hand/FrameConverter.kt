package io.github.thien21112005.slash.hand

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.camera.core.ImageProxy
import androidx.core.graphics.createBitmap

/**
 * Turns RGBA camera frames into upright bitmaps (rotated, and mirrored for a front camera)
 * without allocating per frame: the sensor pixels are copied into a reused source bitmap
 * and drawn rotated into a target the caller provides or a reused one.
 * Owned by the analysis thread.
 */
class FrameConverter {

    private var source: Bitmap? = null
    private var target: Bitmap? = null
    private val targetCanvas = Canvas()
    private val matrix = Matrix()
    private val bounds = RectF()
    private val paint = Paint().apply { isFilterBitmap = false }

    /** Upright size for a frame of [image]: width and height swap at 90 and 270 degrees. */
    fun uprightWidth(image: ImageProxy): Int = if (isSideways(image)) image.height else image.width

    fun uprightHeight(image: ImageProxy): Int = if (isSideways(image)) image.width else image.height

    /**
     * Writes the upright frame into [into] (sized [uprightWidth] x [uprightHeight]) or, when
     * null, into a reused bitmap, and returns it.
     */
    fun convert(image: ImageProxy, mirrored: Boolean, into: Bitmap? = null): Bitmap {
        val src = copySensorPixels(image)
        val out = into ?: reusedTarget(uprightWidth(image), uprightHeight(image))

        matrix.reset()
        matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())
        if (mirrored) matrix.postScale(-1f, 1f)
        bounds.set(0f, 0f, src.width.toFloat(), src.height.toFloat())
        matrix.mapRect(bounds)
        matrix.postTranslate(-bounds.left, -bounds.top)

        targetCanvas.setBitmap(out)
        targetCanvas.drawBitmap(src, matrix, paint)
        targetCanvas.setBitmap(null)
        return out
    }

    private fun copySensorPixels(image: ImageProxy): Bitmap {
        val plane = image.planes[0]
        val tightRows = plane.rowStride == image.width * BYTES_PER_PIXEL &&
            plane.pixelStride == BYTES_PER_PIXEL
        if (!tightRows) return image.toBitmap() // Padded rows: rare, so allocating is acceptable.

        val bitmap = source?.takeIf { it.width == image.width && it.height == image.height }
            ?: createBitmap(image.width, image.height).also { source = it }
        val buffer = plane.buffer
        buffer.rewind()
        bitmap.copyPixelsFromBuffer(buffer)
        return bitmap
    }

    private fun reusedTarget(width: Int, height: Int): Bitmap =
        target?.takeIf { it.width == width && it.height == height }
            ?: createBitmap(width, height).also { target = it }

    private fun isSideways(image: ImageProxy): Boolean = image.imageInfo.rotationDegrees % 180 != 0

    private companion object {
        const val BYTES_PER_PIXEL = 4
    }
}
