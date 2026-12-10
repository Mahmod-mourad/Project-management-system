package com.rafqio.projects.feature.profile.data

import com.rafqio.projects.feature.profile.domain.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ProfileDataModule {
    @Binds
    abstract fun repository(implementation: ProfileRepositoryImpl): ProfileRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): ProfileApi = retrofit.create(ProfileApi::class.java)
    }
}
