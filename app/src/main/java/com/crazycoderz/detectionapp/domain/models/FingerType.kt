package com.crazycoderz.detectionapp.domain.models

enum class FingerType(val displayName: String) {
    THUMB("Thumb"),
    INDEX("Index"),
    MIDDLE("Middle"),
    RING("Ring"),
    LITTLE("Little");

    companion object {
        val scanOrder = listOf(THUMB, INDEX, MIDDLE, RING, LITTLE)
    }
}
