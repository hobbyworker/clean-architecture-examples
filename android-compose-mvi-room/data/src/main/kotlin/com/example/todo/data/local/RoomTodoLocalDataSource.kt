package com.example.todo.data.local

import android.content.Context
import androidx.room3.Room
import androidx.room3.withWriteTransaction
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.todo.data.TodoMapper
import com.example.todo.domain.Todo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * [TodoLocalDataSource] on Room. Only domain [Todo] values leave it; the entities and the DAO stay in the data layer.
 * Room runs the queries off the main thread, so callers can call it from any coroutine.
 */
class RoomTodoLocalDataSource private constructor(private val database: TodoDatabase) : TodoLocalDataSource {
    private val dao = database.todoDao()

    override fun observe(): Flow<List<Todo>> = dao.observeVisible().map { rows -> rows.map(TodoMapper::toTodo) }

    override suspend fun todo(id: UUID): Todo? = dao.find(id.toString())?.let(TodoMapper::toTodo)

    override suspend fun save(todo: Todo) = dao.upsert(TodoMapper.toEntity(todo, pending = true))

    override suspend fun pending(): List<Todo> = dao.pending().map(TodoMapper::toTodo)

    override suspend fun clearPending(sent: List<Todo>) = database.withWriteTransaction {
        for (todo in sent) {
            dao.clearPending(todo.id.toString(), todo.title, todo.isDone, todo.updatedAt.toEpochMilli(), todo.deleted)
        }
    }

    override suspend fun cursor(): Long = dao.cursor() ?: 0

    override suspend fun apply(todos: List<Todo>, latestRevision: Long) = database.withWriteTransaction {
        for (todo in todos) {
            // A change made on this device and not yet sent wins: it will reach the server after this one.
            if (dao.find(todo.id.toString())?.pending == true) continue
            dao.upsert(TodoMapper.toEntity(todo, pending = false))
        }
        dao.setSyncState(SyncStateEntity(cursor = latestRevision))
    }

    /** Closes the database, as quitting the app would. */
    fun close() = database.close()

    companion object {
        /** A database in a file in the app's database folder, kept between launches. */
        fun open(context: Context, name: String): RoomTodoLocalDataSource =
            RoomTodoLocalDataSource(Room.databaseBuilder<TodoDatabase>(context, name).setDriver(AndroidSQLiteDriver()).build())

        /** A database in memory, for tests. */
        fun inMemory(context: Context): RoomTodoLocalDataSource =
            RoomTodoLocalDataSource(Room.inMemoryDatabaseBuilder<TodoDatabase>(context).setDriver(AndroidSQLiteDriver()).build())
    }
}
