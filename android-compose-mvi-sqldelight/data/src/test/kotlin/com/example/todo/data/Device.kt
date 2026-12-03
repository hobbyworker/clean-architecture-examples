package com.example.todo.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.todo.data.local.SqlDelightTodoLocalDataSource
import com.example.todo.data.local.TodoDatabase
import com.example.todo.data.remote.TodoRemoteDataSource
import com.example.todo.domain.AddTodo
import com.example.todo.domain.DeleteTodo
import com.example.todo.domain.ObserveTodos
import com.example.todo.domain.RenameTodo
import com.example.todo.domain.SetTodoDone
import com.example.todo.domain.SyncTodos
import com.example.todo.domain.Todo
import com.example.todo.testing.TestClock
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.Properties
import java.util.UUID

/** One copy of the app: its own database and repository, and the use cases wired the way the app wires them. */
class Device(
    remote: TodoRemoteDataSource,
    private val clock: TestClock,
    val local: SqlDelightTodoLocalDataSource = database(JdbcSqliteDriver.IN_MEMORY),
) {
    val repository = OfflineFirstTodoRepository(local, remote)

    suspend fun add(title: String): Todo = AddTodo(repository, clock::now, UUID::randomUUID)(title)

    suspend fun rename(id: UUID, title: String) = RenameTodo(repository, clock::now)(id, title)

    suspend fun setDone(id: UUID, isDone: Boolean) = SetTodoDone(repository, clock::now)(id, isDone)

    suspend fun delete(id: UUID) = DeleteTodo(repository, clock::now)(id)

    suspend fun sync() = SyncTodos(repository)()

    /** What the screen would show now: the first list the repository sends. */
    suspend fun list(): List<Todo> = ObserveTodos(repository)().first()
}

/** The app's schema on this computer's SQLite through JDBC: in memory, or in [file] to survive a restart. */
fun database(url: String): SqlDelightTodoLocalDataSource =
    SqlDelightTodoLocalDataSource(JdbcSqliteDriver(url, Properties(), TodoDatabase.Schema))

fun database(file: File): SqlDelightTodoLocalDataSource = database("jdbc:sqlite:${file.path}")
