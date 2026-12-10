package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.andThen
import com.rafqio.projects.core.common.fetchRows
import com.rafqio.projects.core.common.map
import com.rafqio.projects.core.common.wholePages
import com.rafqio.projects.core.database.SavedDocuments
import com.rafqio.projects.core.network.apiCall
import com.rafqio.projects.feature.projects.domain.PROJECTS_PAGE_SIZE
import com.rafqio.projects.feature.projects.domain.ProjectDetail
import com.rafqio.projects.feature.projects.domain.ProjectList
import com.rafqio.projects.feature.projects.domain.ProjectRepository
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private const val LIST = "projects"

private fun detailName(projectId: String) = "project/$projectId"

@Singleton
internal class ProjectRepositoryImpl
    @Inject
    constructor(
        private val api: ProjectsApi,
        private val documents: SavedDocuments,
    ) : ProjectRepository {
        /** One writer of the list at a time, so a "load more" can't undo a refresh. */
        private val writingList = Mutex()

        override fun saved(userId: String): Flow<ProjectList?> =
            documents.observe(userId, LIST).map { body -> body?.let { decodeSaved<SavedList>(it)?.toList() } }

        override suspend fun refresh(userId: String): Result<Unit, AppError> =
            writingList.withLock {
                val wanted = wholePages(savedList(userId)?.projects?.size ?: 0, PROJECTS_PAGE_SIZE)
                fetchRows(wanted) { limit, offset -> apiCall { api.projects(limit, offset) } }
                    // Something added between two requests shifts a row into both.
                    .map { save(userId, SavedList(it.rows.distinctBy { row -> row.id }, it.hasMore)) }
            }

        override suspend fun loadMore(userId: String): Result<Unit, AppError> =
            writingList.withLock {
                val soFar = savedList(userId)?.projects.orEmpty()
                apiCall { api.projects(PROJECTS_PAGE_SIZE, offset = soFar.size) }.map { page ->
                    val all = (soFar + page).distinctBy { it.id }
                    save(userId, SavedList(all, hasMore = page.size == PROJECTS_PAGE_SIZE))
                }
            }

        override suspend fun search(text: String): Result<List<ProjectSummary>, AppError> =
            apiCall { api.projects(PROJECTS_PAGE_SIZE, offset = 0, text = text) }
                .map { rows -> rows.map { it.toSummary() } }

        override fun savedDetail(
            userId: String,
            projectId: String,
        ): Flow<ProjectDetail?> =
            documents
                .observe(userId, detailName(projectId))
                .map { body -> body?.let { decodeSaved<SavedDetail>(it)?.toDetail() } }

        override suspend fun refreshDetail(
            userId: String,
            projectId: String,
        ): Result<Unit, AppError> {
            val result =
                apiCall { api.project(projectId) }.andThen { project ->
                    apiCall { api.stats(projectId) }.map { SavedDetail(project, it) }
                }
            // Deleted on the server: the copy goes too, or it would show for ever.
            if (result == Result.Failure(AppError.NotFound)) documents.remove(userId, detailName(projectId))
            return result.map { documents.save(userId, detailName(projectId), Json.encodeToString(it)) }
        }

        private suspend fun savedList(userId: String): SavedList? =
            documents.observe(userId, LIST).first()?.let { decodeSaved<SavedList>(it) }

        private suspend fun save(
            userId: String,
            list: SavedList,
        ) = documents.save(userId, LIST, Json.encodeToString(list))
    }
