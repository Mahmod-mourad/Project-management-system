package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.feature.projects.domain.ProjectRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ProjectsDataModule {
    @Binds
    abstract fun repository(implementation: ProjectRepositoryImpl): ProjectRepository

    companion object {
        @Provides
        fun api(retrofit: Retrofit): ProjectsApi = retrofit.create(ProjectsApi::class.java)
    }
}
