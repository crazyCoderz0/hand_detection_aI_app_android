package com.crazycoderz.detectionapp.matching

import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.sqrt

class MinutiaeMatcher {

    /**
     * Simplistic matcher that compares two sets of hand landmarks.
     * In a real biometric system, this would involve feature extraction (minutiae)
     * from high-res images, but here we use MediaPipe landmarks as a proxy.
     */
    fun match(result1: HandLandmarkerResult, result2: HandLandmarkerResult): Double {
        if (result1.landmarks().isEmpty() || result2.landmarks().isEmpty()) return 0.0

        val landmarks1 = result1.landmarks()[0]
        val landmarks2 = result2.landmarks()[0]

        if (landmarks1.size != landmarks2.size) return 0.0

        var totalDistance = 0.0
        for (i in landmarks1.indices) {
            val p1 = landmarks1[i]
            val p2 = landmarks2[i]
            
            val dx = p1.x() - p2.x()
            val dy = p1.y() - p2.y()
            val dz = p1.z() - p2.z()
            
            totalDistance += sqrt((dx * dx + dy * dy + dz * dz).toDouble())
        }

        val averageDistance = totalDistance / landmarks1.size
        
        // Convert distance to a similarity score (0.0 to 1.0)
        // Smaller distance means higher similarity. 
        // 0.1 is an arbitrary threshold for "identical" in normalized coordinates.
        return (1.0 - (averageDistance / 0.2)).coerceIn(0.0, 1.0)
    }
}
