package com.rafqio.projects.feature.projects

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.domain.ProjectList
import com.rafqio.projects.feature.projects.domain.ProjectRepository
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import kotlinx.coroutines.flow.MutableStateFlow

internal fun signedIn() = FakeSessions(initial = SessionState.SignedIn(Session("t", "me", "org", "member")))

internal fun project(
    id: String,
    name: String = "Project $id",
) = ProjectSummary(id, name, ProjectStatus.InProgress, tasks = 4, members = 2)

internal class FakeProjectRepository : ProjectRepository {
    val list = MutableStateFlow<ProjectList?>(null)
    val detail = MutableStateFlow<ProjectDetail?>(null)
    var failure: AppError? = null
    val searches = mutableListOf<String>()
    val detailsAskedFor = mutableListOf<String>()

    override fun saved(userId: String) = list

    override suspend fun refresh(userId: String) = answer(Unit)

    override suspend fun loadMore(userId: String) = answer(Unit)

    override suspend fun search(text: String): Result<List<ProjectSummary>, AppError> {
        searches += text
        return answer(listOf(project("9", "Found")))
    }

    override fun savedDetail(
        userId: String,
        projectId: String,
    ) = detail

    override suspend fun refreshDetail(
        userId: String,
        projectId: String,
    ): Result<Unit, AppError> {
        detailsAskedFor += projectId
        return answer(Unit)
    }

    private fun <T> answer(value: T): Result<T, AppError> = failure?.let { Result.Failure(it) } ?: Result.Success(value)
}
