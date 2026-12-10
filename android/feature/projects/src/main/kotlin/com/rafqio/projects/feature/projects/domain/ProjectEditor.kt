package com.rafqio.projects.feature.projects.domain

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result

/** Reading and writing one project. Needs the server: nothing here works offline. */
internal interface ProjectEditor {
    suspend fun load(projectId: String): Result<ProjectDraft, AppError>

    suspend fun people(): Result<List<Person>, AppError>

    /** Safe to repeat: the same [projectId] never makes a second project. */
    suspend fun create(
        projectId: String,
        draft: ProjectDraft,
    ): Result<Unit, AppError>

    /** Sends only what differs, so a change someone else made meanwhile is not undone. */
    suspend fun update(
        projectId: String,
        startedFrom: ProjectDraft,
        draft: ProjectDraft,
    ): Result<Unit, AppError>
}
