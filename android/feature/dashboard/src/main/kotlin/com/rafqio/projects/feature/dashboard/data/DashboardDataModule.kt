package com.rafqio.projects.feature.dashboard.data

import com.rafqio.projects.feature.dashboard.domain.DashboardRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DashboardDataModule {
    @Binds
    abstract fun repository(implementation: DashboardRepositoryImpl): DashboardRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): DashboardApi = retrofit.create(DashboardApi::class.java)
    }
}
