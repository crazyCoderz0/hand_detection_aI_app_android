package com.crazycoderz.detectionapp.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import javax.inject.Inject

class CameraResetManager @Inject constructor(
    private val cameraManager: CameraManager
) {
    fun restartCameraPipeline(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        analyzers: List<ImageAnalysis.Analyzer>
    ) {
        cameraManager.restartCameraPipeline(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            analyzers = analyzers
        )
    }

    fun releaseCameraPipeline() {
        cameraManager.releaseUseCases()
    }
}
