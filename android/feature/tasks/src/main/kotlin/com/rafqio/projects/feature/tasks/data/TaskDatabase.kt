package com.rafqio.projects.feature.tasks.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** [position] keeps the server's order. A pure cache: any schema change just drops it. */
@Entity(tableName = "my_tasks", primaryKeys = ["userId", "id"])
internal data class CachedTask(
    val userId: String,
    val id: String,
    val position: Int,
    val title: String,
    val status: String?,
    val priority: String?,
    val projectName: String?,
    val dueDate: String?,
)

@Dao
internal abstract class CachedTaskDao {
    @Query("SELECT * FROM my_tasks WHERE userId = :userId ORDER BY position")
    abstract fun observe(userId: String): Flow<List<CachedTask>>

    @Query("SELECT COUNT(*) FROM my_tasks WHERE userId = :userId")
    abstract suspend fun count(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(tasks: List<CachedTask>)

    @Query("DELETE FROM my_tasks WHERE userId = :userId")
    abstract suspend fun delete(userId: String)

    @Query("DELETE FROM my_tasks")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replace(
        userId: String,
        tasks: List<CachedTask>,
    ) {
        delete(userId)
        insert(tasks)
    }
}

@Database(entities = [CachedTask::class], version = 1, exportSchema = false)
internal abstract class TaskDatabase : RoomDatabase() {
    abstract fun tasks(): CachedTaskDao
}
