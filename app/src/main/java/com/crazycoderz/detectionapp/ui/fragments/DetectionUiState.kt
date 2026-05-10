package com.crazycoderz.detectionapp.ui.fragments

import com.crazycoderz.detectionapp.domain.models.HandType
import com.crazycoderz.detectionapp.matching.MatchingResult

/**
 * Sealed class representing the different UI states during the detection process.
 */
sealed class DetectionUiState {
    object Idle : DetectionUiState()
    object Processing : DetectionUiState()
    data class LiveDetection(
        val handType: HandType,
        val isDorsal: Boolean,
        val fingerCount: Int,
        val gestureName: String,
        val isCentered: Boolean,
        val confidence: Float,
        val brightnessScore: Double,
        val blurScore: Double,
        val captureReady: Boolean,
        val message: String
    ) : DetectionUiState()
    data class PalmDetected(val handType: HandType, val isDorsal: Boolean) : DetectionUiState()
    data class PalmCaptured(val palmId: Long) : DetectionUiState()
    data class FingerScanning(
        val currentFingerIndex: Int,
        val totalFingers: Int,
        val handType: HandType
    ) : DetectionUiState()
    data class FingerMatchResult(val result: MatchingResult) : DetectionUiState()
    data class Error(val message: String) : DetectionUiState()
    data class AllFingersCompleted(val palmId: Long) : DetectionUiState()
}
