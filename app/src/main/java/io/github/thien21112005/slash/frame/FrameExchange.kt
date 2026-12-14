package io.github.thien21112005.slash.frame

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap

/**
 * Triple buffer that hands upright camera frames from the camera thread to the game
 * thread. The writer draws into [beginWrite] and calls [publish]; the reader takes the
 * newest frame with [latest]. Neither side waits, and the bitmap the reader holds is never
 * written until it asks for a newer one.
 */
class FrameExchange {

    private val lock = Any()

    // Writer thread only.
    private var back: Bitmap? = null

    // Guarded by lock.
    private var ready: Bitmap? = null
    private var fresh = false

    // Reader thread only (swapped under lock).
    private var front: Bitmap? = null

    /** Writer: the bitmap to draw the next frame into, sized [width] x [height]. */
    fun beginWrite(width: Int, height: Int): Bitmap =
        back?.takeIf { it.width == width && it.height == height }
            ?: createBitmap(width, height).also { back = it }

    /** Writer: makes the frame drawn into [beginWrite]'s bitmap the newest one. */
    fun publish() {
        synchronized(lock) {
            val previous = ready
            ready = back
            back = previous
            fresh = true
        }
    }

    /** Reader: the newest frame, or the one it already holds, or null before the first frame. */
    fun latest(): Bitmap? {
        synchronized(lock) {
            if (fresh) {
                val previous = front
                front = ready
                ready = previous
                fresh = false
            }
            return front
        }
    }

    /** Forgets published frames, for example when the camera turns off. */
    fun clear() {
        synchronized(lock) {
            ready = null
            front = null
            fresh = false
        }
    }
}
