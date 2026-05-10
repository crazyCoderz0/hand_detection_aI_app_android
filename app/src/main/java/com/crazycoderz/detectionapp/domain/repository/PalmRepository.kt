package com.crazycoderz.detectionapp.domain.repository

import android.graphics.Bitmap
import com.crazycoderz.detectionapp.core.Result
import com.crazycoderz.detectionapp.data.local.entities.CaptureSessionEntity
import com.crazycoderz.detectionapp.data.local.entities.FingerCaptureEntity
import com.crazycoderz.detectionapp.domain.models.FingerType
import com.crazycoderz.detectionapp.domain.models.HandType
import com.crazycoderz.detectionapp.domain.models.PalmMetadata
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for handling palm and finger data.
 * Adheres to Clean Architecture by keeping the domain layer independent of data sources.
 */
interface PalmRepository {
    
    suspend fun savePalmData(
        bitmap: Bitmap,
        handType: HandType,
        brightness: Double,
        blurScore: Double,
        dorsalDetected: Boolean = false,
        detectionConfidence: Float = 0f
    ): Result<Long>

    suspend fun saveFingerData(
        bitmap: Bitmap,
        handType: HandType,
        fingerType: FingerType,
        palmId: Long,
        blurScore: Double,
        brightness: Double,
        dorsalDetected: Boolean,
        matchStatus: String,
        matchScore: Double
    ): Result<String>

    fun getAllPalmRecords(): Flow<List<PalmMetadata>>
    
    suspend fun getPalmRecord(id: Long): PalmMetadata?

    suspend fun completeSessionForPalm(palmId: Long)

    fun observeSessions(): Flow<List<CaptureSessionEntity>>

    suspend fun getSession(id: Long): CaptureSessionEntity?

    suspend fun getFingerCaptures(sessionId: Long): List<FingerCaptureEntity>
}
