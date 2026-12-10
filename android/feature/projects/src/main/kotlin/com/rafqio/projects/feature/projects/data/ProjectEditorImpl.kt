package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.projects.domain.Person
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectEditor
import javax.inject.Inject

internal class ProjectEditorImpl
    @Inject
    constructor(
        private val api: ProjectEditorApi,
    ) : ProjectEditor {
        override suspend fun load(projectId: String): Result<ProjectDraft, AppError> =
            apiCall { api.project(projectId) }.map { it.toDraft() }

        override suspend fun people(): Result<List<Person>, AppError> =
            apiCall { api.people() }.map { rows ->
                rows.map { Person(it.id, it.fullName ?: it.email.orEmpty()) }.sortedBy { it.name.lowercase() }
            }

        override suspend fun create(
            projectId: String,
            draft: ProjectDraft,
        ): Result<Unit, AppError> = apiCall { api.create(newProject(projectId, draft)) }.map { }

        override suspend fun update(
            projectId: String,
            startedFrom: ProjectDraft,
            draft: ProjectDraft,
        ): Result<Unit, AppError> = apiCall { api.update(projectId, changes(startedFrom, draft)) }.map { }
    }
