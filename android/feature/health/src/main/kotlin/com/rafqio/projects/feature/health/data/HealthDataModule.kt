package com.rafqio.projects.feature.health.data

import com.rafqio.projects.feature.health.domain.HealthRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class HealthDataModule {
    @Binds
    abstract fun repository(implementation: HealthRepositoryImpl): HealthRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): HealthApi = retrofit.create(HealthApi::class.java)
    }
}
