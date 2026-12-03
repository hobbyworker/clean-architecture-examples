package com.example.todo.app

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.todo.data.OfflineFirstTodoRepository
import com.example.todo.data.local.SqlDelightTodoLocalDataSource
import com.example.todo.data.remote.RetrofitTodoRemoteDataSource
import com.example.todo.domain.AddTodo
import com.example.todo.domain.DeleteTodo
import com.example.todo.domain.ObserveTodos
import com.example.todo.domain.RenameTodo
import com.example.todo.domain.SetTodoDone
import com.example.todo.domain.SyncTodos
import com.example.todo.domain.TodoRepository
import com.example.todo.presentation.TodoListViewModel
import java.time.Instant
import java.util.UUID

/**
 * The composition root, by hand (Google's "manual dependency injection"): the only class that knows which database
 * and which server are behind the screen. It also hands the domain its clock and new ids.
 */
class AppContainer(context: Context, serverUrl: String) {
    private val repository: TodoRepository = OfflineFirstTodoRepository(
        local = SqlDelightTodoLocalDataSource.open(context, "todo.db"),
        remote = RetrofitTodoRemoteDataSource(serverUrl),
    )

    /** Whole milliseconds: the precision the database and the API keep. */
    private val now = { Instant.ofEpochMilli(System.currentTimeMillis()) }

    /** Makes the screen's view model; Android keeps it while the screen is around, across rotations. */
    val todoListViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TodoListViewModel(
                observeTodos = ObserveTodos(repository),
                addTodo = AddTodo(repository, now, UUID::randomUUID),
                renameTodo = RenameTodo(repository, now),
                setTodoDone = SetTodoDone(repository, now),
                deleteTodo = DeleteTodo(repository, now),
                syncTodos = SyncTodos(repository),
            )
        }
    }
}
