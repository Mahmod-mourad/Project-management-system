package com.rafqio.projects.feature.dashboard.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.database.inMemoryDocuments
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.dashboard.domain.Summary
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

private const val BODY =
    """{"projects":{"total":3,"inProgress":2,"completed":1},""" +
        """"tasks":{"total":10,"open":6,"completed":4,"overdue":2},"myTasks":{"open":5,"overdue":1}}"""

@RunWith(RobolectricTestRunner::class)
internal class DashboardRepositoryImplTest {
    private val server = MockWebServer()
    private val sessions = FakeSessions(initial = SessionState.SignedIn(Session("t", "me", "org", "member")))
    private val documents = inMemoryDocuments(ApplicationProvider.getApplicationContext<Context>(), sessions)
    private val repository by lazy {
        val retrofit = createRetrofit(server.url("/"), createOkHttpClient())
        DashboardRepositoryImpl(retrofit.create(DashboardApi::class.java), documents)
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

    @Test
    fun `saves the server's counts and keeps them when it fails`() =
        runTest {
            reply(BODY)
            reply("{}", code = 503)

            assertEquals(Result.Success(Unit), repository.refresh("me"))
            assertEquals(Result.Failure(AppError.ExternalFailure), repository.refresh("me"))

            assertEquals("/dashboard/summary", server.takeRequest().url.encodedPath)
            assertEquals(Summary(5, 1, 6, 2, 4, 10, 3, 2, 1), repository.saved("me").first())
        }

    @Test
    fun `nothing is kept for someone who has signed out`() =
        runTest {
            reply(BODY)
            sessions.signOut()

            repository.refresh("me")

            assertNull(repository.saved("me").first())
        }

    @Test
    fun `a copy that no longer reads is treated as none`() =
        runTest {
            documents.save("me", "dashboard", """{"old":true}""")

            assertNull(repository.saved("me").first())
        }
}
