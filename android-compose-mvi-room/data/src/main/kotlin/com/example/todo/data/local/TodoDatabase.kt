package com.example.todo.data.local

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

// The Room model of the device database. None of these types leaves the data layer: TodoMapper turns them into
// domain to-dos.

/** A to-do as a row. The time is stored as milliseconds since 1970 (UTC), the precision the API uses. */
@Entity(tableName = "todo")
internal data class TodoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isDone: Boolean,
    val updatedAt: Long,
    val deleted: Boolean,
    /** Changed on this device and not yet accepted by the server. */
    val pending: Boolean,
)

/** One row: the latest revision this device has brought in from the server. */
@Entity(tableName = "sync_state")
internal data class SyncStateEntity(
    @PrimaryKey val id: Int = 0,
    val cursor: Long,
)

/** The queries, checked against the tables when the module compiles. */
@Dao
internal interface TodoDao {
    /** Room runs this again whenever the table changes, so the screen follows every write. */
    @Query("SELECT * FROM todo WHERE deleted = 0 ORDER BY updatedAt DESC")
    fun observeVisible(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todo WHERE id = :id")
    suspend fun find(id: String): TodoEntity?

    @Upsert
    suspend fun upsert(todo: TodoEntity)

    @Query("SELECT * FROM todo WHERE pending = 1")
    suspend fun pending(): List<TodoEntity>

    /** A to-do changed again while it was being sent no longer matches what was sent, so it keeps its mark. */
    @Query(
        "UPDATE todo SET pending = 0 WHERE id = :id AND title = :title AND isDone = :isDone " +
            "AND updatedAt = :updatedAt AND deleted = :deleted",
    )
    suspend fun clearPending(id: String, title: String, isDone: Boolean, updatedAt: Long, deleted: Boolean)

    @Query("SELECT cursor FROM sync_state WHERE id = 0")
    suspend fun cursor(): Long?

    @Upsert
    suspend fun setSyncState(state: SyncStateEntity)
}

@Database(entities = [TodoEntity::class, SyncStateEntity::class], version = 1)
internal abstract class TodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}
