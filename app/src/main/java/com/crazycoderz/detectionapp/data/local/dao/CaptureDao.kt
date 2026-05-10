package com.crazycoderz.detectionapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.crazycoderz.detectionapp.data.local.entities.CaptureSessionEntity
import com.crazycoderz.detectionapp.data.local.entities.DeviceAnalyticsEntity
import com.crazycoderz.detectionapp.data.local.entities.FingerCaptureEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CaptureDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: CaptureSessionEntity): Long

    @Query("UPDATE capture_sessions SET palmCaptureId = :palmId, status = :status WHERE id = :sessionId")
    suspend fun attachPalm(sessionId: Long, palmId: Long, status: String = "PALM_CAPTURED")

    @Query("UPDATE capture_sessions SET completedAt = :completedAt, status = :status WHERE id = :sessionId")
    suspend fun completeSession(sessionId: Long, completedAt: Long = System.currentTimeMillis(), status: String = "COMPLETED")

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFingerCapture(capture: FingerCaptureEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeviceAnalytics(analytics: DeviceAnalyticsEntity): Long

    @Query("SELECT * FROM capture_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<CaptureSessionEntity>>

    @Query("SELECT * FROM capture_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): CaptureSessionEntity?

    @Query("SELECT * FROM finger_captures WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getFingerCaptures(sessionId: Long): List<FingerCaptureEntity>

    @Query("SELECT * FROM finger_captures ORDER BY timestamp DESC")
    fun observeFingerCaptures(): Flow<List<FingerCaptureEntity>>

    @Query("SELECT * FROM device_analytics WHERE sessionId = :sessionId ORDER BY timestamp DESC")
    suspend fun getAnalytics(sessionId: Long): List<DeviceAnalyticsEntity>
}
