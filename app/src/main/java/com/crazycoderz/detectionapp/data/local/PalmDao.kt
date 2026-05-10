package com.crazycoderz.detectionapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.crazycoderz.detectionapp.domain.models.PalmMetadata
import kotlinx.coroutines.flow.Flow

@Dao
interface PalmDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPalmMetadata(metadata: PalmMetadata): Long

    @Query("SELECT * FROM palm_metadata ORDER BY timestamp DESC")
    fun getAllPalmMetadata(): Flow<List<PalmMetadata>>

    @Query("SELECT * FROM palm_metadata WHERE id = :id")
    suspend fun getPalmMetadataById(id: Long): PalmMetadata?

    @Query("DELETE FROM palm_metadata")
    suspend fun deleteAll()
}
