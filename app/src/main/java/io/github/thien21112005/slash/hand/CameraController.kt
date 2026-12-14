package io.github.thien21112005.slash.hand

import android.content.Context
import android.util.Size
import android.view.Surface
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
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

/**
 * Binds a small preview and an RGBA analysis stream to a lifecycle. Prefers the front
 * camera and falls back to the back camera. Call [start], [stop] and [setTargetRotation]
 * on the main thread only.
 */
class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
) {
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private var provider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var analysis: ImageAnalysis? = null
    private var targetRotation = Surface.ROTATION_0

    /** Bumped by every [start] and [stop] so a late provider callback cannot rebind. */
    private var generation = 0

    val isRunning: Boolean get() = analysis != null

    fun start(
        surfaceProvider: Preview.SurfaceProvider,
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
                bind(future.get(), surfaceProvider, analyzerExecutor, sink)
            } catch (e: Exception) {
                stop()
                onError(e)
            }
        }, mainExecutor)
    }

    fun stop() {
        generation++
        analysis?.clearAnalyzer()
        val bound = listOfNotNull(preview, analysis)
        if (bound.isNotEmpty()) provider?.unbind(*bound.toTypedArray())
        preview = null
        analysis = null
    }

    /** Keeps analysis frames upright when the display turns (for example a 180° flip). */
    fun setTargetRotation(rotation: Int) {
        targetRotation = rotation
        preview?.targetRotation = rotation
        analysis?.targetRotation = rotation
    }

    private fun bind(
        cameraProvider: ProcessCameraProvider,
        surfaceProvider: Preview.SurfaceProvider,
        analyzerExecutor: Executor,
        sink: CameraFrameSink,
    ) {
        provider = cameraProvider
        val front = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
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

        val newPreview = Preview.Builder()
            .setResolutionSelector(resolution)
            .setTargetRotation(targetRotation)
            .build()
            .also { it.setSurfaceProvider(surfaceProvider) }

        val newAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolution)
            .setTargetRotation(targetRotation)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { it.setAnalyzer(analyzerExecutor) { image -> sink.onFrame(image, front) } }

        cameraProvider.bindToLifecycle(lifecycleOwner, selector, newPreview, newAnalysis)
        preview = newPreview
        analysis = newAnalysis
    }

    private companion object {
        // CameraX matches sizes after rotating to the target orientation: portrait is 3:4.
        const val ANALYSIS_WIDTH = 480
        const val ANALYSIS_HEIGHT = 640
    }
}
