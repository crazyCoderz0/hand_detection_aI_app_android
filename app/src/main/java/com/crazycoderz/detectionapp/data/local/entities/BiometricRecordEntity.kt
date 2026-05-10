package com.crazycoderz.detectionapp.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "biometric_records")
data class BiometricRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val type: String, // "PALM" or "FINGER"
    val handSide: String, // "LEFT" or "RIGHT"
    val fingerName: String?, // "THUMB", "INDEX", etc.
    val imagePath: String,
    val brightnessScore: Float,
    val exposureState: String,
    val focusDistance: Float,
    val aperture: Float,
    val focalLength: Float,
    val cameraId: String,
    val deviceId: String,
    val blurScore: Double,
    val minutiaeData: String // JSON representation of keypoints/vectors
)
