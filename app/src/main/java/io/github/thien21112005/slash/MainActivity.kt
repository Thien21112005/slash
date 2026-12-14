package io.github.thien21112005.slash

import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.thien21112005.slash.frame.FrameExchange
import io.github.thien21112005.slash.game.CameraControls
import io.github.thien21112005.slash.game.GameView
import io.github.thien21112005.slash.hand.CameraController
import io.github.thien21112005.slash.hand.HandTracker
import io.github.thien21112005.slash.hand.Lens
import io.github.thien21112005.slash.ui.CameraPermissionFlow

/**
 * Single activity. Hosts the game view, which draws the camera feed full screen behind the game
 * and its own pixel buttons; this activity owns the camera behind those buttons.
 * The camera is off until the player turns it on; touch always works.
 */
class MainActivity : ComponentActivity() {

    private lateinit var gameView: GameView

    private lateinit var camera: CameraController
    private lateinit var tracker: HandTracker
    private lateinit var permission: CameraPermissionFlow
    private var cameraOn = false
    private var lens = Lens.FRONT
    private val frames = FrameExchange()

    /**
     * A 180° flip keeps the same size, so no configuration change arrives; listen to the
     * display so camera frames stay upright if the system ever turns the window over.
     */
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) = updateCameraRotation()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.game_view)

        camera = CameraController(this, this)
        tracker = HandTracker(this, frames)
        gameView.handFeed = tracker
        gameView.cameraFrames = frames
        permission = CameraPermissionFlow(this) { setCameraOn(true) }
        gameView.cameraControls = object : CameraControls {
            override fun toggleCamera() = runOnUiThread {
                if (cameraOn) setCameraOn(false) else permission.request()
            }

            override fun switchLens() = runOnUiThread {
                lens = if (lens == Lens.FRONT) Lens.BACK else Lens.FRONT
                if (cameraOn) startCamera()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        getSystemService(DisplayManager::class.java).registerDisplayListener(displayListener, null)
        updateCameraRotation()
    }

    override fun onStop() {
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
        super.onStop()
    }

    override fun onDestroy() {
        camera.stop()
        tracker.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun setCameraOn(on: Boolean) {
        cameraOn = on
        if (on) {
            tracker.open()
            startCamera()
        } else {
            camera.stop()
            tracker.close()
        }
    }

    private fun startCamera() {
        camera.start(lens, tracker.analyzerExecutor, tracker, tracker::onCameraError)
    }

    private fun updateCameraRotation() {
        camera.setTargetRotation(ContextCompat.getDisplayOrDefault(this).rotation)
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
