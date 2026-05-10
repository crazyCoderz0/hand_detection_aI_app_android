package com.crazycoderz.detectionapp.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "device_analytics")
data class DeviceAnalyticsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val deviceId: String,
    val cameraId: String,
    val cameraType: String,
    val focalLength: Float,
    val aperture: Float,
    val focusDistance: Float,
    val brightnessScore: Double,
    val blurScore: Double,
    val lightingCondition: String,
    val timestamp: Long = System.currentTimeMillis()
)
