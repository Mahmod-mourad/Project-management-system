package com.rafqio.projects.core.database

import android.content.Context
import androidx.room.Room
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SignedOutCleanup
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun documents(
        @ApplicationContext context: Context,
        sessions: SessionRepository,
    ): SavedDocuments {
        val database =
            Room
                .databaseBuilder(context, DocumentDatabase::class.java, "saved-answers.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        return SavedDocuments(database.documents(), sessions)
    }

    @Provides
    @IntoSet
    fun cleanup(documents: SavedDocuments): SignedOutCleanup = documents
}

/** A real database that lives in memory, for the tests of the repositories that use it. */
fun inMemoryDocuments(
    context: Context,
    sessions: SessionRepository,
): SavedDocuments {
    val database = Room.inMemoryDatabaseBuilder(context, DocumentDatabase::class.java).build()
    return SavedDocuments(database.documents(), sessions)
}
