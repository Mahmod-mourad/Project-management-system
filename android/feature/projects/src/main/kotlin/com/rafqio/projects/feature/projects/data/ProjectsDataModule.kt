package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.feature.projects.domain.ProjectEditor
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

    @Binds
    abstract fun editor(implementation: ProjectEditorImpl): ProjectEditor

    companion object {
        @Provides
        fun editorApi(retrofit: Retrofit): ProjectEditorApi = retrofit.create(ProjectEditorApi::class.java)

        @Provides
        fun api(retrofit: Retrofit): ProjectsApi = retrofit.create(ProjectsApi::class.java)
    }
}
