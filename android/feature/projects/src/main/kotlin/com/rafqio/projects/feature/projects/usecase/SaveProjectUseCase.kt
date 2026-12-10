package com.rafqio.projects.feature.projects.usecase

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectEditor
import javax.inject.Inject

internal class SaveProjectUseCase
    @Inject
    constructor(
        private val editor: ProjectEditor,
    ) {
        /** No [startedFrom] is a new project. */
        suspend operator fun invoke(
            projectId: String,
            draft: ProjectDraft,
            startedFrom: ProjectDraft?,
        ): Result<Unit, AppError> =
            if (startedFrom == null) {
                editor.create(projectId, draft.tidied())
            } else {
                // Both sides, so spaces already on the server are not taken for an edit.
                editor.update(projectId, startedFrom.tidied(), draft.tidied())
            }

        private fun ProjectDraft.tidied() = copy(name = name.trim(), description = description.trim())
    }
