package com.crazycoderz.detectionapp.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.crazycoderz.detectionapp.domain.models.HandType

@Entity(tableName = "capture_sessions")
data class CaptureSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val handType: HandType,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val palmCaptureId: Long? = null,
    val status: String = "IN_PROGRESS",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String = "Address unavailable",
    val city: String = "",
    val state: String = "",
    val country: String = "",
    val postalCode: String = ""
)
