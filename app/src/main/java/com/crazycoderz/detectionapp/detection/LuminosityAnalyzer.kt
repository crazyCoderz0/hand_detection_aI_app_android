package com.crazycoderz.detectionapp.detection

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/**
 * Analyzer to calculate the average luminosity of the image.
 * Optimized with a primitive loop for performance.
 */
class LuminosityAnalyzer(private val listener: (Double) -> Unit) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        val buffer = image.planes[0].buffer
        val count = buffer.remaining()
        var sum = 0L
        
        // Optimization: Use a primitive loop to avoid object creation and overhead
        for (i in 0 until count) {
            sum += buffer.get(i).toInt() and 0xFF
        }
        
        val luma = sum.toDouble() / count
        listener(luma)
    }

    companion object {
        const val THRESHOLD_LOW_LIGHT = 40.0
        const val THRESHOLD_BRIGHT_LIGHT = 200.0
    }
}
