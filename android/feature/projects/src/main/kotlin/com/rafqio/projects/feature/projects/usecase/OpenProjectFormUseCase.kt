package com.rafqio.projects.feature.projects.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.andThen
import com.rafqio.projects.core.common.map
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectEditor
import com.rafqio.projects.feature.projects.domain.ProjectForm
import javax.inject.Inject

internal class OpenProjectFormUseCase
    @Inject
    constructor(
        private val editor: ProjectEditor,
    ) {
        /** No [projectId] is a new project. */
        suspend operator fun invoke(projectId: String?): Result<ProjectForm, AppError> {
            val draft = if (projectId == null) Result.Success(ProjectDraft()) else editor.load(projectId)
            return draft.andThen { project -> editor.people().map { ProjectForm(project, it) } }
        }
    }
