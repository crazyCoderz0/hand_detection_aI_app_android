package com.crazycoderz.detectionapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.crazycoderz.detectionapp.data.local.dao.CaptureDao
import com.crazycoderz.detectionapp.data.local.entities.CaptureSessionEntity
import com.crazycoderz.detectionapp.data.local.entities.DeviceAnalyticsEntity
import com.crazycoderz.detectionapp.data.local.entities.FingerCaptureEntity
import com.crazycoderz.detectionapp.domain.models.PalmMetadata

@Database(
    entities = [
        PalmMetadata::class,
        CaptureSessionEntity::class,
        FingerCaptureEntity::class,
        DeviceAnalyticsEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun palmDao(): PalmDao
    abstract fun captureDao(): CaptureDao
}
