package com.rafqio.projects.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "documents", primaryKeys = ["userId", "name"])
internal data class Document(
    val userId: String,
    val name: String,
    val body: String,
)

@Dao
internal interface DocumentDao {
    @Query("SELECT body FROM documents WHERE userId = :userId AND name = :name")
    fun observe(
        userId: String,
        name: String,
    ): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(document: Document)

    @Query("DELETE FROM documents WHERE userId = :userId AND name = :name")
    suspend fun remove(
        userId: String,
        name: String,
    )

    @Query("DELETE FROM documents")
    suspend fun removeAll()
}

/** A pure cache: any schema change just drops it. */
@Database(entities = [Document::class], version = 1, exportSchema = false)
internal abstract class DocumentDatabase : RoomDatabase() {
    abstract fun documents(): DocumentDao
}
