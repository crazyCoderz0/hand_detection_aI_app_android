package com.crazycoderz.detectionapp.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.crazycoderz.detectionapp.domain.models.FingerType
import com.crazycoderz.detectionapp.domain.models.HandType

@Entity(tableName = "finger_captures")
data class FingerCaptureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val palmId: Long,
    val handType: HandType,
    val fingerType: FingerType,
    val imagePath: String,
    val blurScore: Double,
    val brightnessScore: Double,
    val dorsalDetected: Boolean,
    val matchStatus: String,
    val matchScore: Double,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String = "Address unavailable",
    val city: String = "",
    val state: String = "",
    val country: String = "",
    val postalCode: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val metadataJsonPath: String = ""
)
