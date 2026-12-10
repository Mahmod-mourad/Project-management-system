package com.rafqio.projects.feature.tasks.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class CachedTaskDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), TaskDatabase::class.java)
            .build()
    private val dao = database.tasks()

    @After
    fun close() = database.close()

    private fun row(
        id: String,
        position: Int,
        user: String = "me",
    ) = CachedTask(user, id, position, "Task $id", "todo", "low", null, null)

    private suspend fun ids(user: String = "me") = dao.observe(user).first().map { it.id }

    @Test
    fun `reads back in the server's order`() =
        runTest {
            dao.insert(listOf(row("b", 1), row("a", 0)))

            assertEquals(listOf("a", "b"), ids())
        }

    @Test
    fun `replacing drops what is gone and leaves other people's rows`() =
        runTest {
            dao.insert(listOf(row("old", 0), row("theirs", 0, user = "them")))

            dao.replace("me", listOf(row("new", 0)))

            assertEquals(listOf("new"), ids())
            assertEquals(listOf("theirs"), ids("them"))
        }

    @Test
    fun `a row that arrives twice is kept once`() =
        runTest {
            dao.insert(listOf(row("a", 0)))
            dao.insert(listOf(row("a", 1)))

            assertEquals(1, dao.count("me"))
        }

    @Test
    fun `signing out empties everything`() =
        runTest {
            dao.insert(listOf(row("a", 0), row("b", 0, user = "them")))

            dao.deleteAll()

            assertEquals(emptyList<String>(), ids() + ids("them"))
        }
}
