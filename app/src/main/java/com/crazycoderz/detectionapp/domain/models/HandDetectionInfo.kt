package com.crazycoderz.detectionapp.domain.models

data class HandDetectionInfo(
    val isHandDetected: Boolean,
    val fingerCount: Int,
    val isPalm: Boolean,
    val confidence: Float,
    val landmarks: List<Landmark>
)

data class Landmark(
    val x: Float,
    val y: Float,
    val z: Float
)
