package com.rafqio.projects.feature.notifications.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.database.inMemoryDocuments
import com.rafqio.projects.core.network.createOkHttpClient
import com.rafqio.projects.core.network.createRetrofit
import com.rafqio.projects.feature.notifications.domain.NOTIFICATIONS_PAGE_SIZE
import com.rafqio.projects.feature.notifications.domain.NotificationTarget
import com.rafqio.projects.feature.notifications.signedIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

private const val PAGE =
    """[{"id":"1","title":"New task","message":"m","read":false,""" +
        """"data":{"type":"task_assigned","task_id":"t"},"created_at":"2026-12-10T12:00:00.5+00:00"},""" +
        """{"id":"2","title":"Project updated","message":"m","read":false,"data":{"project_id":"p"}},""" +
        """{"id":"3","title":"Alert","message":"m","read":true,"data":{"task_id":7},"created_at":"soon"}]"""

@RunWith(RobolectricTestRunner::class)
internal class NotificationRepositoryImplTest {
    private val server = MockWebServer()
    private val sessions = signedIn()
    private val documents = inMemoryDocuments(ApplicationProvider.getApplicationContext<Context>(), sessions)
    private val repository by lazy {
        val retrofit = createRetrofit(server.url("/"), createOkHttpClient())
        NotificationRepositoryImpl(retrofit.create(NotificationsApi::class.java), documents)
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

    private suspend fun saved() = repository.saved("me").first()!!.notifications

    @Test
    fun `a page is saved with what each one is about`() =
        runTest {
            reply(PAGE)

            assertEquals(Result.Success(Unit), repository.refresh("me"))

            assertEquals("limit=30&offset=0", server.takeRequest().url.encodedQuery)
            assertEquals(
                listOf(NotificationTarget.Task("t"), NotificationTarget.Project("p"), null),
                saved().map { it.target },
            )
            assertEquals(Instant.parse("2026-12-10T12:00:00.500Z"), saved().first().sentAt)
            assertEquals(null, saved().last().sentAt)
        }

    @Test
    fun `reading one marks the saved copy only when the server agreed`() =
        runTest {
            reply(PAGE)
            reply("{}", code = 503)
            reply("""{"id":"1"}""")
            repository.refresh("me")

            assertEquals(Result.Failure(AppError.ExternalFailure), repository.markRead("me", "1"))
            assertEquals(listOf(false, false, true), saved().map { it.read })
            assertEquals(Result.Success(Unit), repository.markRead("me", "1"))

            assertEquals(listOf(true, false, true), saved().map { it.read })
            server.takeRequest()
            server.takeRequest()
            val sent = server.takeRequest()
            assertEquals("PATCH", sent.method)
            assertEquals("/notifications/1/read", sent.url.encodedPath)
        }

    private fun page(ids: IntRange) =
        ids.joinToString(prefix = "[", postfix = "]") { """{"id":"$it","title":"t","message":"m"}""" }

    @Test
    fun `load more asks past what is saved and adds it`() =
        runTest {
            reply(page(1..NOTIFICATIONS_PAGE_SIZE))
            reply(page(31..31))
            repository.refresh("me")

            repository.loadMore("me")

            server.takeRequest()
            assertEquals("30", server.takeRequest().url.queryParameter("offset"))
            assertEquals(31, saved().size)
            assertEquals(false, repository.saved("me").first()?.hasMore)
        }

    /** The API before paging ignores limit and offset, and answers with everything again. */
    @Test
    fun `a page with nothing new ends the list`() =
        runTest {
            reply(page(1..NOTIFICATIONS_PAGE_SIZE))
            reply(page(1..NOTIFICATIONS_PAGE_SIZE))
            repository.refresh("me")

            repository.loadMore("me")

            assertEquals(false, repository.saved("me").first()?.hasMore)
        }

    @Test
    fun `mark all reads every saved one`() =
        runTest {
            reply(PAGE)
            reply("""{"message":"ok"}""", code = 201)
            repository.refresh("me")

            assertEquals(Result.Success(Unit), repository.markAllRead("me"))

            assertEquals(listOf(true, true, true), saved().map { it.read })
        }
}
