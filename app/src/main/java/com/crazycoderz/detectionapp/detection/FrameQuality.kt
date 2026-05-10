package com.crazycoderz.detectionapp.detection

data class FrameQuality(
    val brightnessScore: Double = 0.0,
    val blurScore: Double = 0.0,
    val lightingState: LightingState = LightingState.UNKNOWN,
    val blurState: QualityState = QualityState.UNKNOWN,
    val focusStable: Boolean = false
) {
    val isCaptureReady: Boolean
        get() = lightingState == LightingState.NORMAL &&
            blurState == QualityState.PASS &&
            focusStable
}

enum class LightingState {
    LOW,
    NORMAL,
    BRIGHT,
    UNKNOWN
}

enum class QualityState {
    PASS,
    FAIL,
    UNKNOWN
}
