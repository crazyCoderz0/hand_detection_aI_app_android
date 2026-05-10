package com.crazycoderz.detectionapp.matching

import com.crazycoderz.detectionapp.domain.models.HandDetectionResult
import com.crazycoderz.detectionapp.domain.models.PalmMetadata
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Realistic simulated matching engine for palm and finger landmarks.
 * In a real-world scenario, this would interface with a C++ biometric engine (like Neurotechnology or similar).
 */
@Singleton
class MatchingEngine @Inject constructor() {

    /**
     * Verifies if a detected finger matches the previously enrolled palm record.
     */
    fun matchFingerToPalm(
        fingerDetection: HandDetectionResult,
        enrolledPalm: PalmMetadata,
        expectedFingerIndex: Int // 0 to 4
    ): MatchingResult {
        if (expectedFingerIndex !in 0..4) {
            return MatchingResult.IncorrectFinger()
        }
        
        // 1. Hand Consistency Check
        if (fingerDetection.handType != enrolledPalm.handType) {
            return MatchingResult.MismatchedHand
        }

        // 2. Dorsal Check
        if (fingerDetection.isDorsal) {
            return MatchingResult.DorsalDetected
        }

        val similarityScore = calculateSimulatedSimilarity(fingerDetection, enrolledPalm)

        return when {
            similarityScore >= 0.55 -> MatchingResult.Success("Finger matched successfully", similarityScore)
            similarityScore >= 0.35 -> MatchingResult.Failure("Finger does not match", similarityScore)
            else -> MatchingResult.IncorrectFinger(similarityScore)
        }
    }

    private fun calculateSimulatedSimilarity(
        detection: HandDetectionResult,
        enrolledPalm: PalmMetadata
    ): Double {
        val landmarks = detection.results.landmarks().firstOrNull() ?: return 0.0
        if (landmarks.size < 21) return 0.0

        val wrist = landmarks[0]
        val featureLandmarks = listOf(landmarks[4], landmarks[8], landmarks[12], landmarks[16], landmarks[20])
        val distances = featureLandmarks.map { point ->
            sqrt(
                (point.x() - wrist.x()).toDouble().let { it * it } +
                    (point.y() - wrist.y()).toDouble().let { it * it } +
                    (point.z() - wrist.z()).toDouble().let { it * it }
            )
        }
        val normalizedFingerScore = distances.average().coerceIn(0.0, 1.0)
        return (1.0 - abs(normalizedFingerScore - enrolledPalm.orientationScore)).coerceIn(0.0, 1.0)
    }
}

sealed class MatchingResult {
    abstract val score: Double

    data class Success(val message: String, override val score: Double) : MatchingResult()
    data class Failure(val reason: String, override val score: Double) : MatchingResult()
    data class IncorrectFinger(override val score: Double = 0.0) : MatchingResult()
    data object MismatchedHand : MatchingResult() {
        override val score: Double = 0.0
    }
    data object DorsalDetected : MatchingResult() {
        override val score: Double = 0.0
    }
}
