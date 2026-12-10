package com.rafqio.projects.feature.auth.data

import com.rafqio.projects.feature.auth.domain.AuthRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AuthDataModule {
    @Binds
    abstract fun repository(implementation: AuthRepositoryImpl): AuthRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)
    }
}
