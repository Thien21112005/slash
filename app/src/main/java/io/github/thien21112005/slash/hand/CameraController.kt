package io.github.thien21112005.slash.hand

import android.content.Context
import android.util.Size
import android.view.Surface
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executor

/** Receives camera frames on the analysis executor. It must close [image] when done. */
fun interface CameraFrameSink {
    /** [mirrored] is true for a front camera: the frame must be flipped to look like a mirror. */
    fun onFrame(image: ImageProxy, mirrored: Boolean)
}

enum class Lens { FRONT, BACK }

/**
 * Binds one RGBA analysis stream to a lifecycle. The same frames feed hand tracking and,
 * upright, the full-screen camera background, so the two always match. Falls back to the
 * other lens when the requested one is missing. Call every method on the main thread.
 */
class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
) {
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private var provider: ProcessCameraProvider? = null
    private var analysis: ImageAnalysis? = null
    private var targetRotation = Surface.ROTATION_0

    /** Bumped by every [start] and [stop] so a late provider callback cannot rebind. */
    private var generation = 0

    val isRunning: Boolean get() = analysis != null

    fun start(
        lens: Lens,
        analyzerExecutor: Executor,
        sink: CameraFrameSink,
        onError: (Throwable) -> Unit,
    ) {
        stop()
        val requested = ++generation
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (requested != generation) return@addListener
            try {
                bind(future.get(), lens, analyzerExecutor, sink)
            } catch (e: Exception) {
                stop()
                onError(e)
            }
        }, mainExecutor)
    }

    fun stop() {
        generation++
        analysis?.let {
            it.clearAnalyzer()
            provider?.unbind(it)
        }
        analysis = null
    }

    /** Keeps analysis frames upright when the display turns. */
    fun setTargetRotation(rotation: Int) {
        targetRotation = rotation
        analysis?.targetRotation = rotation
    }

    private fun bind(
        cameraProvider: ProcessCameraProvider,
        lens: Lens,
        analyzerExecutor: Executor,
        sink: CameraFrameSink,
    ) {
        provider = cameraProvider
        val hasFront = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
        val hasBack = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
        val front = when (lens) {
            Lens.FRONT -> hasFront || !hasBack
            Lens.BACK -> !hasBack
        }
        val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

        val resolution = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(ANALYSIS_WIDTH, ANALYSIS_HEIGHT),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                ),
            )
            .build()

        val newAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolution)
            .setTargetRotation(targetRotation)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { it.setAnalyzer(analyzerExecutor) { image -> sink.onFrame(image, front) } }

        cameraProvider.bindToLifecycle(lifecycleOwner, selector, newAnalysis)
        analysis = newAnalysis
    }

    private companion object {
        // CameraX matches sizes after rotating to the target orientation: portrait is 3:4.
        const val ANALYSIS_WIDTH = 480
        const val ANALYSIS_HEIGHT = 640
    }
}
