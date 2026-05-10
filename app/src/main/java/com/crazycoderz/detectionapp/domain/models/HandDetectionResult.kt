package com.crazycoderz.detectionapp.domain.models

import android.graphics.Bitmap
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

/**
 * Domain model representing the result of hand detection.
 * Includes the bitmap used for detection to avoid redundant conversions in the pipeline.
 */
data class HandDetectionResult(
    val results: HandLandmarkerResult,
    val inputImageHeight: Int,
    val inputImageWidth: Int,
    val handType: HandType = HandType.UNKNOWN,
    val isDorsal: Boolean = false,
    val fingerCount: Int = 0,
    val gestureName: String = "No hand",
    val confidence: Float = 0f,
    val isCentered: Boolean = false,
    val bitmap: Bitmap? = null
)
