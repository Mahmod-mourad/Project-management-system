package com.rafqio.projects.feature.tasks.data

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.tasks.domain.PAGE_SIZE
import com.rafqio.projects.feature.tasks.domain.Task
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import com.rafqio.projects.feature.tasks.domain.TaskStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TaskRepositoryImplTest {
    private val server = MockWebServer()
    private val cache = FakeCachedTaskDao()

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private val repository by lazy {
        TaskRepositoryImpl(createRetrofit(server.url("/"), createOkHttpClient()).create(TasksApi::class.java), cache)
    }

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

    private fun page(ids: IntRange) =
        ids.joinToString(prefix = "[", postfix = "]") { """{"id":"$it","title":"T$it"}""" }

    private fun sent() = server.takeRequest().url

    private suspend fun savedIds() = repository.saved("me").first().map { it.id.toInt() }

    @Test
    fun `refresh asks for my first page and saves it`() =
        runTest {
            reply(
                """[{"id":"1","title":"Ship","status":"in_review","priority":"urgent",""" +
                    """"project":{"id":"p","name":"Web"},"due_date":"2026-12-24"}]""",
            )

            assertEquals(Result.Success(false), repository.refresh("me"))

            val url = sent()
            assertEquals("/tasks", url.encodedPath)
            assertEquals("assignee_id=me&limit=30&offset=0", url.encodedQuery)
            val expected =
                Task("1", "Ship", TaskStatus.InReview, TaskPriority.Urgent, "Web", LocalDate.of(2026, 12, 24))
            assertEquals(listOf(expected), repository.saved("me").first())
        }

    @Test
    fun `values from a newer server don't lose the list`() =
        runTest {
            reply("""[{"id":"1","title":"T","status":"blocked","priority":null,"due_date":"soon","new":1}]""")

            repository.refresh("me")

            val task = repository.saved("me").first().single()
            assertEquals(TaskStatus.Unknown, task.status)
            assertEquals(TaskPriority.Unknown, task.priority)
            assertEquals(null, task.dueDate)
        }

    @Test
    fun `load more asks past what is saved and adds to it`() =
        runTest {
            reply(page(1..PAGE_SIZE))
            reply(page(31..32))

            assertEquals(Result.Success(true), repository.refresh("me"))
            assertEquals(Result.Success(false), repository.loadMore("me"))

            sent()
            assertEquals("30", sent().queryParameter("offset"))
            assertEquals((1..32).toList(), savedIds())
        }

    @Test
    fun `a failed refresh keeps the saved list`() =
        runTest {
            reply(page(1..2))
            reply("{}", code = 503)
            repository.refresh("me")

            assertEquals(Result.Failure(AppError.ExternalFailure), repository.refresh("me"))
            assertEquals(listOf(1, 2), savedIds())
        }

    @Test
    fun `search sends the text and saves nothing`() =
        runTest {
            reply(page(7..7))

            val found = repository.search("me", "ship it")

            assertEquals("ship it", sent().queryParameter("q"))
            assertEquals("7", (found as Result.Success).value.single().id)
            assertEquals(emptyList<Int>(), savedIds())
        }

    @Test
    fun `signing out during a refresh leaves nothing behind`() =
        runTest {
            reply(page(1..2))
            val refresh = launch { repository.refresh("me") }
            runCurrent()

            repository.clear()
            refresh.join()

            assertEquals(emptyList<Int>(), savedIds())
        }
}
