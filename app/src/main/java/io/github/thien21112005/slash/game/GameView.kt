package io.github.thien21112005.slash.game

import android.content.Context
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Hosts the game loop. The loop runs only while the surface exists, so it stops
 * automatically when the app goes to the background.
 */
class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private val renderer = GameRenderer(context)
    private var loop: GameLoop? = null

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        loop = GameLoop(holder, renderer).also { it.start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        renderer.onScreenSizeChanged(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        loop?.stopAndJoin()
        loop = null
    }
}
