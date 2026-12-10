package com.rafqio.projects.feature.startup.data

import com.rafqio.projects.feature.startup.domain.StartupRepository
import com.rafqio.projects.feature.startup.domain.TimeSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class StartupDataModule {
    @Binds
    abstract fun repository(implementation: StartupRepositoryImpl): StartupRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): StartupApi = retrofit.create(StartupApi::class.java)

        @Provides
        fun time(): TimeSource = TimeSource { System.currentTimeMillis() }
    }
}
