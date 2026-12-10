package com.rafqio.projects.feature.projects.data

import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.projects.domain.ProjectDraft
import com.rafqio.projects.feature.projects.domain.ProjectPriority
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ProjectEditorImplTest {
    private val server = MockWebServer()
    private val editor by lazy {
        val retrofit = createRetrofit(server.url("/"), createOkHttpClient())
        ProjectEditorImpl(retrofit.create(ProjectEditorApi::class.java))
    }

    @Before
    fun start() = server.start()

    @After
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
    fun `a new project names its id and sends what is empty as empty, so a retry can clear it`() =
        runTest {
            reply("""{"id":"n"}""")

            editor.create("n", ProjectDraft(name = "Launch", memberIds = setOf("b", "a")))

            assertEquals(
                """{"name":"Launch","description":null,"status":"planning","priority":"medium",""" +
                    """"start_date":null,"end_date":null,"team_member_ids":["a","b"],"id":"n"}""",
                sentBody(),
            )
        }

    @Test
    fun `an update sends only what changed`() =
        runTest {
            reply(
                """{"name":"Web","status":"paused","priority":"low","end_date":"2026-12-24",""" +
                    """"team_members":[{"user":{"id":"a"}},{"user":null}]}""",
            )
            reply("""{"id":"p"}""")
            val loaded = (editor.load("p") as Result.Success).value
            assertEquals(null, loaded.status)
            assertEquals(setOf("a"), loaded.memberIds)

            editor.update("p", loaded, loaded.copy(endDate = null, priority = ProjectPriority.High))

            server.takeRequest()
            assertEquals("""{"priority":"high","end_date":null}""", sentBody())
        }
}
