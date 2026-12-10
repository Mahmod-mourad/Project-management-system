package com.rafqio.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafqio.projects.core.common.SessionRepository
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.common.SignedOutCleanup
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The one thing the app's top level decides on: who is signed in. */
@HiltViewModel
internal class SessionViewModel
    @Inject
    constructor(
        sessions: SessionRepository,
        cleanups: Set<@JvmSuppressWildcards SignedOutCleanup>,
    ) : ViewModel() {
        val state: StateFlow<SessionState> = sessions.state

        init {
            viewModelScope.launch {
                sessions.state
                    .filter { it == SessionState.SignedOut }
                    .collect { cleanups.forEach { it.clear() } }
            }
        }
    }
