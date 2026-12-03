package com.example.todo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.todo.data.local.RoomTodoLocalDataSource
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
import java.util.UUID

/** One copy of the app: its own database and repository, and the use cases wired the way the app wires them. */
class Device(
    remote: TodoRemoteDataSource,
    private val clock: TestClock,
    val local: RoomTodoLocalDataSource = RoomTodoLocalDataSource.inMemory(context()),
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

/** The test application's context, which Robolectric provides. */
fun context(): Context = ApplicationProvider.getApplicationContext()
