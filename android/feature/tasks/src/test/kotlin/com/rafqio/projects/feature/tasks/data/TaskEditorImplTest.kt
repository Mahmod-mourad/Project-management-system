package com.rafqio.projects.feature.tasks.data

import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.tasks.domain.TaskDraft
import com.rafqio.projects.feature.tasks.domain.TaskPriority
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class TaskEditorImplTest {
    private val server = MockWebServer()
    private val editor by lazy {
        TaskEditorImpl(createRetrofit(server.url("/"), createOkHttpClient()).create(TaskEditorApi::class.java))
    }

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun reply(body: String) =
        server.enqueue(
            MockResponse
                .Builder()
                .body(body)
                .build(),
        )

    private fun sentBody() = server.takeRequest().body?.utf8()

    @Test
    fun `a new task names its id`() =
        runTest {
            reply("""{"id":"n"}""")

            editor.create("n", TaskDraft(title = "Call", dueDate = LocalDate.of(2026, 12, 24)))

            assertEquals(
                """{"title":"Call","description":null,"project_id":null,"assignee_id":null,""" +
                    """"due_date":"2026-12-24","status":"todo","priority":"medium","id":"n"}""",
                sentBody(),
            )
        }

    @Test
    fun `an update sends only what changed, with null for what was emptied`() =
        runTest {
            reply("""{"title":"T","status":"blocked","priority":"high","description":"old","assignee_id":"a"}""")
            reply("""{"id":"t"}""")
            val loaded = (editor.load("t") as Result.Success).value
            assertEquals(null, loaded.status)

            editor.update("t", loaded, loaded.copy(description = "", priority = TaskPriority.Low))

            server.takeRequest()
            assertEquals("""{"description":null,"priority":"low"}""", sentBody())
        }
}
