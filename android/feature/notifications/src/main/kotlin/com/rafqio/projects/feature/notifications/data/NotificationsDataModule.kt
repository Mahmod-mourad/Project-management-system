package com.rafqio.projects.feature.notifications.data

import com.rafqio.projects.feature.notifications.domain.NotificationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NotificationsDataModule {
    @Binds
    abstract fun repository(implementation: NotificationRepositoryImpl): NotificationRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): NotificationsApi = retrofit.create(NotificationsApi::class.java)
    }
}
