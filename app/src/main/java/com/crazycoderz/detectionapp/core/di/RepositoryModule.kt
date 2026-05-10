package com.crazycoderz.detectionapp.core.di

import com.crazycoderz.detectionapp.data.repository.PalmRepositoryImpl
import com.crazycoderz.detectionapp.domain.repository.PalmRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPalmRepository(
        palmRepositoryImpl: PalmRepositoryImpl
    ): PalmRepository
}
