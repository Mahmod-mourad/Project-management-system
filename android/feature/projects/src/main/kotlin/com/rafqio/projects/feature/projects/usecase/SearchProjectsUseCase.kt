package com.rafqio.projects.feature.projects.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.projects.domain.ProjectRepository
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import javax.inject.Inject

/** The server refuses a longer search. */
private const val MAX_SEARCH_LENGTH = 100

internal class SearchProjectsUseCase
    @Inject
    constructor(
        private val projects: ProjectRepository,
    ) {
        suspend operator fun invoke(text: String): Result<List<ProjectSummary>, AppError> =
            projects.search(text.trim().take(MAX_SEARCH_LENGTH))
    }
