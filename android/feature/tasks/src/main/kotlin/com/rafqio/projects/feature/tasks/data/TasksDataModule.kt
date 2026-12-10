package com.rafqio.projects.feature.tasks.data

import android.content.Context
import androidx.room.Room
import com.rafqio.projects.core.common.SignedOutCleanup
import com.rafqio.projects.feature.tasks.domain.TaskEditor
import com.rafqio.projects.feature.tasks.domain.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class TasksDataModule {
    @Binds
    abstract fun repository(implementation: TaskRepositoryImpl): TaskRepository

    @Binds
    @IntoSet
    abstract fun cleanup(implementation: TaskRepositoryImpl): SignedOutCleanup

    @Binds
    abstract fun editor(implementation: TaskEditorImpl): TaskEditor

    companion object {
        @Provides
        fun api(retrofit: Retrofit): TasksApi = retrofit.create(TasksApi::class.java)

        @Provides
        fun editorApi(retrofit: Retrofit): TaskEditorApi = retrofit.create(TaskEditorApi::class.java)

        @Provides
        @Singleton
        fun database(
            @ApplicationContext context: Context,
        ): TaskDatabase =
            Room
                .databaseBuilder(context, TaskDatabase::class.java, "tasks-cache.db")
                // A cache of what the server has: dropping it loses nothing.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        @Provides
        fun cache(database: TaskDatabase): CachedTaskDao = database.tasks()
    }
}
