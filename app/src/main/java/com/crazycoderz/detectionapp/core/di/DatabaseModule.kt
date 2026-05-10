package com.crazycoderz.detectionapp.core.di

import android.content.Context
import androidx.room.Room
import com.crazycoderz.detectionapp.data.local.AppDatabase
import com.crazycoderz.detectionapp.data.local.PalmDao
import com.crazycoderz.detectionapp.data.local.dao.CaptureDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "finger_detection_db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun providePalmDao(database: AppDatabase): PalmDao {
        return database.palmDao()
    }

    @Provides
    fun provideCaptureDao(database: AppDatabase): CaptureDao {
        return database.captureDao()
    }
}
