package com.rafqio.projects.feature.projects

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.feature.projects.domain.Person
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectEditor
import kotlinx.coroutines.delay

internal class FakeProjectEditor : ProjectEditor {
    var project = ProjectDraft(name = "Web", memberIds = setOf("a"))
    var saveFailure: AppError? = null
    val created = mutableListOf<Pair<String, ProjectDraft>>()
    val updated = mutableListOf<Pair<ProjectDraft, ProjectDraft>>()

    override suspend fun load(projectId: String): Result<ProjectDraft, AppError> = Result.Success(project)

    override suspend fun people(): Result<List<Person>, AppError> = Result.Success(listOf(Person("a", "Sara")))

    override suspend fun create(
        projectId: String,
        draft: ProjectDraft,
    ): Result<Unit, AppError> {
        delay(1)
        created += projectId to draft
        return answer()
    }

    override suspend fun update(
        projectId: String,
        startedFrom: ProjectDraft,
        draft: ProjectDraft,
    ): Result<Unit, AppError> {
        updated += startedFrom to draft
        return answer()
    }

    private fun answer(): Result<Unit, AppError> = saveFailure?.let { Result.Failure(it) } ?: Result.Success(Unit)
}
