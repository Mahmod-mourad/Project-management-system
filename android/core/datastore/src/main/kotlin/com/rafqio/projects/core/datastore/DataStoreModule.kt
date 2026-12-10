package com.rafqio.projects.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.rafqio.projects.core.common.SessionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DataStoreModule {
    /**
     * One session for the app's whole life, so one scope that never ends.
     * This provider is where the dispatcher is chosen; the repository gets
     * the scope injected, and its tests pass their own.
     */
    @Provides
    @Singleton
    fun sessionRepository(
        @ApplicationContext context: Context,
    ): SessionRepository {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = sessionDataStore(scope) { context.preferencesDataStoreFile("session") }
        return DataStoreSessionRepository(store, AesGcmTokenCipher(KeystoreKeySource()), scope)
    }
}

/** A damaged file means signed out, not a crash on every start. */
internal fun sessionDataStore(
    scope: CoroutineScope,
    file: () -> File,
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = file,
    )
