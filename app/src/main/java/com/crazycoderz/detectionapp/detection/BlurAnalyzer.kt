package com.crazycoderz.detectionapp.detection

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import org.opencv.android.Utils
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import timber.log.Timber

/**
 * Uses OpenCV Laplacian variance to detect image blur.
 * High variance = Sharp image. Low variance = Blurry image.
 */
class BlurAnalyzer(private val onBlurScoreCalculated: (Double) -> Unit) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        val startTime = System.currentTimeMillis()
        try {
            val bitmap = image.toBitmap()
            val mat = Mat()
            Utils.bitmapToMat(bitmap, mat)
            
            // Convert to grayscale
            val grayMat = Mat()
            Imgproc.cvtColor(mat, grayMat, Imgproc.COLOR_RGBA2GRAY)
            
            // Calculate Laplacian
            val laplacianMat = Mat()
            Imgproc.Laplacian(grayMat, laplacianMat, CvType.CV_64F)
            
            // Calculate variance using standard deviation
            val mean = org.opencv.core.MatOfDouble()
            val stdDev = org.opencv.core.MatOfDouble()
            org.opencv.core.Core.meanStdDev(laplacianMat, mean, stdDev)
            
            val stdDevValue = stdDev.get(0, 0)[0]
            val variance = stdDevValue * stdDevValue
            
            onBlurScoreCalculated(variance)
            
            mat.release()
            grayMat.release()
            laplacianMat.release()
            mean.release()
            stdDev.release()
            
            val duration = System.currentTimeMillis() - startTime
            if (duration > 50) { // Log if slower than 50ms
                Timber.w("Blur analysis took $duration ms")
            }
        } catch (e: Exception) {
            Timber.e(e, "Blur analysis failed")
        }
    }

    companion object {
        const val BLUR_THRESHOLD = 100.0
    }
}
