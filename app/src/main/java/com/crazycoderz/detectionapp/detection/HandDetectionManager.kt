package com.crazycoderz.detectionapp.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.crazycoderz.detectionapp.domain.models.HandDetectionResult
import com.crazycoderz.detectionapp.domain.models.HandType
import com.crazycoderz.detectionapp.utils.HandUtils
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager for MediaPipe Hand Landmarker.
 * Handles initialization and processing of frames.
 */
@Singleton
class HandDetectionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var handLandmarker: HandLandmarker? = null

    init {
        setupHandLandmarker()
    }

    private fun setupHandLandmarker() {
        val baseOptionsBuilder = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")

        try {
            val optionsBuilder = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptionsBuilder.build())
                .setMinHandDetectionConfidence(0.35f)
                .setMinTrackingConfidence(0.35f)
                .setMinHandPresenceConfidence(0.35f)
                .setNumHands(1)
                .setRunningMode(RunningMode.IMAGE) // Using IMAGE mode for manual ImageProxy processing

            handLandmarker = HandLandmarker.createFromOptions(context, optionsBuilder.build())
        } catch (e: Exception) {
            Timber.e(e, "Hand Landmarker failed to initialize")
        }
    }

    fun detectHand(imageProxy: ImageProxy): HandDetectionResult? {
        val startTime = System.currentTimeMillis()
        val handLandmarker = handLandmarker ?: run {
            setupHandLandmarker()
            handLandmarker ?: return null
        }
        val bitmap = imageProxy.toBitmap().rotate(imageProxy.imageInfo.rotationDegrees)
        val mpImage = BitmapImageBuilder(bitmap).build()
        val landmarkResult = handLandmarker.detect(mpImage)

        if (landmarkResult.landmarks().isEmpty()) {
            return null
        }
        
        val bestHandedness = landmarkResult.handedness().firstOrNull()?.firstOrNull()
        val handType = if (bestHandedness != null) {
            val label = bestHandedness.categoryName()
            if (label == "Left") HandType.LEFT else HandType.RIGHT
        } else {
            HandType.UNKNOWN
        }

        val isDorsal = checkIsDorsal(landmarkResult)
        val fingerCount = HandUtils.countFingers(landmarkResult)
        val isCentered = isHandCentered(landmarkResult)

        val duration = System.currentTimeMillis() - startTime
        if (duration > 100) {
            Timber.w("MediaPipe Hand Detection took $duration ms")
        }

        return HandDetectionResult(
            results = landmarkResult,
            inputImageHeight = bitmap.height,
            inputImageWidth = bitmap.width,
            handType = handType,
            isDorsal = isDorsal,
            fingerCount = fingerCount,
            gestureName = HandUtils.describeGesture(fingerCount),
            confidence = bestHandedness?.score() ?: 0f,
            isCentered = isCentered,
            bitmap = bitmap
        )
    }

    /**
     * Heuristic to detect if it's the dorsal (back) or palmar side.
     * Based on landmark orientation.
     */
    private fun checkIsDorsal(result: HandLandmarkerResult): Boolean {
        if (result.landmarks().isEmpty()) return false
        
        val landmarks = result.landmarks()[0]
        val handedness = result.handedness()[0][0].categoryName() // "Left" or "Right"
        
        // Landmark 0: Wrist, 5: Index MCP, 17: Pinky MCP
        // Cross product of (Wrist to Index) and (Wrist to Pinky) gives the normal vector of the palm.
        // If the normal vector points towards the camera, it's the palm.
        // Since we are in 2D (MediaPipe landmarks have Z but it's relative), 
        // a simple way is checking the relative order of landmarks.
        
        val wrist = landmarks[0]
        val indexBase = landmarks[5]
        val pinkyBase = landmarks[17]
        
        // Calculate 2D cross product: (x1-x0)*(y2-y0) - (y1-y0)*(x2-x0)
        val crossProduct = (indexBase.x() - wrist.x()) * (pinkyBase.y() - wrist.y()) -
                           (indexBase.y() - wrist.y()) * (pinkyBase.x() - wrist.x())
        
        // For Right hand, if crossProduct > 0, palm is facing us. If < 0, dorsal. (Depends on coordinate system)
        // MediaPipe X increases right, Y increases down.
        // Let's refine: Palm side for Right hand usually has Thumb on the "left" (from camera view) 
        // relative to other fingers when palm is open.
        
        val thumbTip = landmarks[4]
        val middleTip = landmarks[12]
        val thumbDepth = thumbTip.z()
        val middleDepth = middleTip.z()
        val depthSuggestsBack = thumbDepth > middleDepth

        val orderingSuggestsBack = if (handedness == "Right") {
            crossProduct < 0
        } else {
            crossProduct > 0
        }
        return orderingSuggestsBack && depthSuggestsBack
    }

    private fun isHandCentered(result: HandLandmarkerResult): Boolean {
        val landmarks = result.landmarks().firstOrNull() ?: return false
        val minX = landmarks.minOf { it.x() }
        val maxX = landmarks.maxOf { it.x() }
        val minY = landmarks.minOf { it.y() }
        val maxY = landmarks.maxOf { it.y() }
        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        val width = maxX - minX
        val height = maxY - minY
        return centerX in 0.35f..0.65f &&
            centerY in 0.30f..0.75f &&
            width in 0.18f..0.85f &&
            height in 0.20f..0.90f
    }

    fun close() {
        handLandmarker?.close()
        handLandmarker = null
    }

    private fun Bitmap.rotate(rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) return this
        val matrix = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
        }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }
}
