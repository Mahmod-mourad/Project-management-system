package com.rafqio.projects.feature.projects.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.database.inMemoryDocuments
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.projects.domain.PROJECTS_PAGE_SIZE
import com.rafqio.projects.feature.projects.domain.ProjectStatus
import com.rafqio.projects.feature.projects.domain.ProjectSummary
import com.rafqio.projects.feature.projects.signedIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

private const val DETAIL =
    """{"id":"p","name":"Web","description":" ","status":"on_hold","start_date":"2026-01-02","end_date":null,""" +
        """"tasks":[{"id":"1","title":"Ship","status":"completed"},{"id":"2","title":"Test","status":"todo"}],""" +
        """"team_members":[{"user":{"id":"u","full_name":"Sara"}},{"user":null}]}"""
private const val STATS = """{"totalTasks":2,"completedTasks":1,"teamMembers":2,"completionRate":50}"""

@RunWith(RobolectricTestRunner::class)
internal class ProjectRepositoryImplTest {
    private val server = MockWebServer()
    private val sessions = signedIn()
    private val documents = inMemoryDocuments(ApplicationProvider.getApplicationContext<Context>(), sessions)
    private val repository by lazy {
        val retrofit = createRetrofit(server.url("/"), createOkHttpClient())
        ProjectRepositoryImpl(retrofit.create(ProjectsApi::class.java), documents)
    }

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    private fun reply(
        body: String,
        code: Int = 200,
    ) = server.enqueue(
        MockResponse
            .Builder()
            .code(code)
            .body(body)
            .build(),
    )

    private fun page(ids: IntRange) = ids.joinToString(prefix = "[", postfix = "]") { """{"id":"$it","name":"P$it"}""" }

    private suspend fun savedIds() =
        repository
            .saved("me")
            .first()
            ?.projects
            .orEmpty()
            .map { it.id.toInt() }

    @Test
    fun `refresh saves the first page with its counts`() =
        runTest {
            reply(
                """[{"id":"p","name":"Web","status":"in_progress","tasks":[{"count":7}],""" +
                    """"team_members":[{"user":{"full_name":"Sara"}}]}]""",
            )

            assertEquals(Result.Success(Unit), repository.refresh("me"))

            assertEquals("limit=30&offset=0", server.takeRequest().url.encodedQuery)
            val expected = ProjectSummary("p", "Web", ProjectStatus.InProgress, tasks = 7, members = 1)
            assertEquals(listOf(expected), repository.saved("me").first()?.projects)
        }

    @Test
    fun `load more adds the next page, and a failed refresh keeps both`() =
        runTest {
            reply(page(1..PROJECTS_PAGE_SIZE))
            reply(page(31..31))
            reply("{}", code = 503)

            repository.refresh("me")
            repository.loadMore("me")
            assertEquals(Result.Failure(AppError.ExternalFailure), repository.refresh("me"))

            server.takeRequest()
            assertEquals("30", server.takeRequest().url.queryParameter("offset"))
            assertEquals((1..31).toList(), savedIds())
            assertEquals(false, repository.saved("me").first()?.hasMore)
        }

    @Test
    fun `search saves nothing`() =
        runTest {
            reply(page(7..7))

            repository.search("web")

            assertEquals("web", server.takeRequest().url.queryParameter("q"))
            assertNull(repository.saved("me").first())
        }

    @Test
    fun `detail is saved with the server's progress`() =
        runTest {
            reply(DETAIL)
            reply(STATS)

            assertEquals(Result.Success(Unit), repository.refreshDetail("me", "p"))

            assertEquals("/projects/p", server.takeRequest().url.encodedPath)
            assertEquals("/projects/p/stats", server.takeRequest().url.encodedPath)
            val detail = repository.savedDetail("me", "p").first()!!
            assertNull(detail.description)
            assertEquals(ProjectStatus.OnHold, detail.status)
            assertEquals(LocalDate.of(2026, 1, 2), detail.startDate)
            assertEquals(listOf("Sara"), detail.team)
            assertEquals(listOf(true, false), detail.tasks.map { it.done })
            assertEquals(50, detail.completionPercent)
        }

    @Test
    fun `a project deleted on the server loses its saved copy`() =
        runTest {
            reply(DETAIL)
            reply(STATS)
            reply("{}", code = 404)
            repository.refreshDetail("me", "p")

            assertEquals(Result.Failure(AppError.NotFound), repository.refreshDetail("me", "p"))

            assertNull(repository.savedDetail("me", "p").first())
        }

    @Test
    fun `signing out removes everything saved, and one person never reads another's`() =
        runTest {
            reply(page(1..2))
            repository.refresh("me")
            assertNull(repository.saved("other").first())

            documents.clear()

            assertNull(repository.saved("me").first())
        }
}
