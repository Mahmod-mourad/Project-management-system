package com.rafqio.projects.feature.tasks.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeCachedTaskDao : CachedTaskDao() {
    val rows = MutableStateFlow(emptyList<CachedTask>())

    override fun observe(userId: String) =
        rows.map { all -> all.filter { it.userId == userId }.sortedBy { it.position } }

    override suspend fun count(userId: String) = rows.value.count { it.userId == userId }

    override suspend fun insert(tasks: List<CachedTask>) {
        val ids = tasks.map { it.id }
        rows.value = rows.value.filterNot { it.id in ids } + tasks
    }

    override suspend fun delete(userId: String) {
        rows.value = rows.value.filterNot { it.userId == userId }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}
