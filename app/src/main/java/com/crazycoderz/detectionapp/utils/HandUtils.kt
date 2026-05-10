package com.crazycoderz.detectionapp.utils

import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

/**
 * Utility class for hand landmark calculations.
 */
object HandUtils {

    /**
     * Counts the number of extended fingers based on landmarks.
     */
    fun countFingers(result: HandLandmarkerResult): Int {
        if (result.landmarks().isEmpty()) return 0
        
        val landmarks = result.landmarks()[0]
        val handedness = result.handedness().firstOrNull()?.firstOrNull()?.categoryName().orEmpty()
        var count = 0

        // Thumb: Check if tip is to the left/right of the base depending on handedness
        // Simple heuristic: compare X or Y depending on orientation. 
        // For simplicity, we check if the tip is further from the wrist than the IP joint.
        
        // Finger indices in MediaPipe:
        // Thumb: 1-4, Index: 5-8, Middle: 9-12, Ring: 13-16, Pinky: 17-20
        // Tip indices: 4, 8, 12, 16, 20
        
        val fingerTips = listOf(8, 12, 16, 20)
        for (tipIndex in fingerTips) {
            if (landmarks[tipIndex].y() < landmarks[tipIndex - 2].y()) {
                count++
            }
        }
        
        // Thumb (special case)
        val thumbIsOpen = if (handedness == "Left") {
            landmarks[4].x() > landmarks[3].x()
        } else {
            landmarks[4].x() < landmarks[3].x()
        }
        if (thumbIsOpen) {
            count++
        }

        return count
    }

    fun describeGesture(fingerCount: Int): String = when (fingerCount) {
        0 -> "Fist"
        1 -> "One finger"
        2 -> "Two fingers"
        3 -> "Three fingers"
        4 -> "Four fingers"
        5 -> "Open palm"
        else -> "Hand detected"
    }

    /**
     * Extracts a simulated minutiae vector from landmarks.
     */
    fun extractSimulatedMinutiae(result: HandLandmarkerResult): DoubleArray {
        if (result.landmarks().isEmpty()) return doubleArrayOf()
        
        // We use the distances between landmarks as a "signature"
        val landmarks = result.landmarks()[0]
        val signature = mutableListOf<Double>()
        
        for (i in 0 until landmarks.size) {
            for (j in i + 1 until landmarks.size) {
                val dx = landmarks[i].x() - landmarks[j].x()
                val dy = landmarks[i].y() - landmarks[j].y()
                signature.add(Math.sqrt((dx * dx + dy * dy).toDouble()))
            }
        }
        
        return signature.toDoubleArray()
    }
}
