package com.crazycoderz.detectionapp.domain.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "palm_metadata")
data class PalmMetadata(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val handType: HandType,
    val brightnessScore: Double,
    val blurScore: Double,
    val exposureState: Int,
    val focusDistance: Float,
    val aperture: Float,
    val focalLength: Float,
    val cameraId: String,
    val cameraType: String,
    val lightingCondition: String,
    val deviceId: String,
    val imagePath: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sessionId: Long = 0,
    val metadataJsonPath: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String = "Address unavailable",
    val city: String = "",
    val state: String = "",
    val country: String = "",
    val postalCode: String = "",
    val dorsalDetected: Boolean = false,
    val detectionConfidence: Float = 0f,
    // Simulated minutiae data
    val ridgeEndpointCount: Int,
    val orientationScore: Double
)
