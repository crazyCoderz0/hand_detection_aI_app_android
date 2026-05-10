package com.crazycoderz.detectionapp.camera

import android.content.Context
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject

/**
 * Enterprise-level Camera Manager using CameraX.
 * Handles lifecycle, multiple analyzers, and camera controls.
 */
class CameraManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var preview: Preview? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var imageCapture: ImageCapture? = null
    private var lastLumaAdjustmentMs: Long = 0L

    private var cameraExecutor: ExecutorService = newCameraExecutor()
    private var bindingInProgress = false

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        analyzers: List<ImageAnalysis.Analyzer>,
        selector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    ) {
        restartCameraPipeline(lifecycleOwner, previewView, analyzers, selector)
    }

    fun restartCameraPipeline(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        analyzers: List<ImageAnalysis.Analyzer>,
        selector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    ) {
        if (bindingInProgress) return
        bindingInProgress = true
        ensureExecutor()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            cameraProvider = try {
                cameraProviderFuture.get()
            } catch (e: Exception) {
                Timber.e(e, "Failed to get camera provider")
                null
            } ?: run {
                bindingInProgress = false
                return@addListener
            }

            releaseUseCases()

            // 1. Preview
            preview = Preview.Builder()
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .build()
                .also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

            // 2. Image Capture
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .build()

            // 3. Image Analysis (Multi-analyzer proxy)
            imageAnalysis = ImageAnalysis.Builder()
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor, CompositeAnalyzer(analyzers))
                }

            try {
                cameraProvider?.unbindAll()
                camera = cameraProvider?.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture,
                    imageAnalysis
                )
                startCenterAutoFocus(previewView)
            } catch (exc: Exception) {
                Timber.e(exc, "Use case binding failed")
            } finally {
                bindingInProgress = false
            }

        }, ContextCompat.getMainExecutor(context))
    }

    fun setFlashMode(enabled: Boolean) {
        camera?.cameraControl?.enableTorch(enabled)
    }

    fun setExposure(value: Int) {
        camera?.cameraControl?.setExposureCompensationIndex(value)
    }

    fun adjustForLuminosity(luma: Double) {
        val now = System.currentTimeMillis()
        if (now - lastLumaAdjustmentMs < 1_500L) return
        lastLumaAdjustmentMs = now

        val exposureState = camera?.cameraInfo?.exposureState ?: return
        if (!exposureState.isExposureCompensationSupported) return

        val range = exposureState.exposureCompensationRange
        val target = when {
            luma < 40.0 -> range.upper / 2
            luma > 200.0 -> range.lower / 2
            else -> 0
        }.coerceIn(range.lower, range.upper)
        camera?.cameraControl?.setExposureCompensationIndex(target)
    }

    private fun startCenterAutoFocus(previewView: PreviewView) {
        val point = previewView.meteringPointFactory.createPoint(
            previewView.width / 2f,
            previewView.height / 2f
        )
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        ).setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS).build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    fun releaseUseCases() {
        imageAnalysis?.clearAnalyzer()
        imageAnalysis = null
        imageCapture = null
        preview = null
        camera = null
        cameraProvider?.unbindAll()
    }

    fun shutdown() {
        releaseUseCases()
        cameraExecutor.shutdownNow()
    }

    private fun ensureExecutor() {
        if (cameraExecutor.isShutdown || cameraExecutor.isTerminated) {
            cameraExecutor = newCameraExecutor()
        }
    }

    private fun newCameraExecutor(): ExecutorService {
        return Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "biometric-camera-analysis").apply {
                priority = Thread.NORM_PRIORITY - 1
            }
        }
    }
}
