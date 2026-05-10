package com.crazycoderz.detectionapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.crazycoderz.detectionapp.data.local.entities.BiometricRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BiometricDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: BiometricRecordEntity): Long

    @Query("SELECT * FROM biometric_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<BiometricRecordEntity>>

    @Query("SELECT * FROM biometric_records WHERE type = 'PALM' AND handSide = :handSide LIMIT 1")
    suspend fun getPalmRecord(handSide: String): BiometricRecordEntity?

    @Query("DELETE FROM biometric_records")
    suspend fun deleteAll()
}
