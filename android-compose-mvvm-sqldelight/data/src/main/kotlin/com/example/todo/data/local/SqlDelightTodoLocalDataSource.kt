package com.example.todo.data.local

import android.content.Context
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.todo.data.TodoMapper
import com.example.todo.domain.Todo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * [TodoLocalDataSource] on SQLDelight: the queries of `Todo.sq`, called through the functions SQLDelight generated.
 * Only domain [Todo] values leave it. The driver is blocking, so every call runs on [dispatcher], off the main thread.
 */
class SqlDelightTodoLocalDataSource internal constructor(
    private val driver: SqlDriver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TodoLocalDataSource {
    private val queries = TodoDatabase(driver).todoQueries

    /** SQLDelight runs the query again whenever a statement changes the table, so the screen follows every write. */
    override fun observe(): Flow<List<Todo>> =
        queries.visible().asFlow().mapToList(dispatcher).map { rows -> rows.map(TodoMapper::toTodo) }

    override suspend fun todo(id: UUID): Todo? = withContext(dispatcher) {
        queries.find(id.toString()).executeAsOneOrNull()?.let(TodoMapper::toTodo)
    }

    override suspend fun save(todo: Todo) {
        withContext(dispatcher) { queries.save(TodoMapper.toEntity(todo, pending = true)) }
    }

    override suspend fun pending(): List<Todo> = withContext(dispatcher) {
        queries.pending().executeAsList().map(TodoMapper::toTodo)
    }

    override suspend fun clearPending(sent: List<Todo>) = withContext(dispatcher) {
        queries.transaction {
            for (todo in sent) {
                queries.clearPending(
                    id = todo.id.toString(),
                    title = todo.title,
                    isDone = todo.isDone,
                    updatedAt = todo.updatedAt.toEpochMilli(),
                    deleted = todo.deleted,
                )
            }
        }
    }

    override suspend fun cursor(): Long = withContext(dispatcher) {
        queries.cursor().executeAsOneOrNull() ?: 0
    }

    override suspend fun apply(todos: List<Todo>, latestRevision: Long) = withContext(dispatcher) {
        queries.transaction {
            for (todo in todos) {
                // A change made on this device and not yet sent wins: it will reach the server after this one.
                if (queries.find(todo.id.toString()).executeAsOneOrNull()?.pending == true) continue
                queries.save(TodoMapper.toEntity(todo, pending = false))
            }
            queries.setCursor(latestRevision)
        }
    }

    /** Closes the database, as quitting the app would. */
    fun close() = driver.close()

    companion object {
        /** A database in a file in the app's database folder, kept between launches. */
        fun open(context: Context, name: String): SqlDelightTodoLocalDataSource =
            SqlDelightTodoLocalDataSource(AndroidSqliteDriver(TodoDatabase.Schema, context, name))
    }
}
