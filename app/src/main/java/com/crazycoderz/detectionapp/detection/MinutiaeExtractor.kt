package com.crazycoderz.detectionapp.detection

import android.graphics.PointF
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Simulates biometric minutiae extraction from hand landmarks.
 * In a real-world scenario, this would involve processing the raw ridge patterns from a high-res image.
 */
@Singleton
class MinutiaeExtractor @Inject constructor() {

    data class MinutiaeData(
        val endpoints: List<PointF>,
        val orientationScore: Double,
        val vector: DoubleArray
    )

    fun extractSimulatedMinutiae(result: HandLandmarkerResult): MinutiaeData {
        if (result.landmarks().isEmpty()) {
            return MinutiaeData(emptyList(), 0.0, doubleArrayOf())
        }

        val landmarks = result.landmarks()[0]
        
        // Simulate stable ridge endpoints from landmark positions.
        val endpoints = mutableListOf<PointF>()
        repeat(20) {
            val baseLandmark = landmarks[it % landmarks.size]
            val offset = ((it % 5) - 2) * 0.002f
            endpoints.add(
                PointF(
                    baseLandmark.x() + offset,
                    baseLandmark.y() - offset
                )
            )
        }

        // Generate a pseudo-unique vector based on landmark distances
        val vector = mutableListOf<Double>()
        for (i in 0 until 5) {
            val p1 = landmarks[i * 4]
            val p2 = landmarks[i * 4 + 4]
            val dist = Math.sqrt(
                Math.pow((p1.x() - p2.x()).toDouble(), 2.0) +
                Math.pow((p1.y() - p2.y()).toDouble(), 2.0)
            )
            vector.add(dist)
        }

        return MinutiaeData(
            endpoints = endpoints,
            orientationScore = vector.average().coerceIn(0.0, 1.0),
            vector = vector.toDoubleArray()
        )
    }
}
