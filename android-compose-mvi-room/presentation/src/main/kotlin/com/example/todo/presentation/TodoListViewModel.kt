package com.example.todo.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todo.domain.AddTodo
import com.example.todo.domain.DeleteTodo
import com.example.todo.domain.ObserveTodos
import com.example.todo.domain.RenameTodo
import com.example.todo.domain.SetTodoDone
import com.example.todo.domain.SyncTodos
import com.example.todo.domain.TodoError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The screen state of the to-do list (MVI): one immutable [TodoListState] and one way in, [onIntent]. Each intent
 * becomes work for the use cases, and each outcome goes through [TodoListReducer] to make the next state. The screen
 * decides nothing; the words it shows for each problem live in the app module.
 */
class TodoListViewModel(
    observeTodos: ObserveTodos,
    private val addTodo: AddTodo,
    private val renameTodo: RenameTodo,
    private val setTodoDone: SetTodoDone,
    private val deleteTodo: DeleteTodo,
    private val syncTodos: SyncTodos,
    private val syncInterval: Duration = 60.seconds,
) : ViewModel() {
    private val _state = MutableStateFlow(TodoListState())
    val state: StateFlow<TodoListState> = _state.asStateFlow()

    private var syncTimer: Job? = null

    init {
        // The rows follow the database for as long as the view model lives.
        observeTodos().onEach { reduce(TodoListResult.TodosChanged(it)) }.launchIn(viewModelScope)
    }

    fun onIntent(intent: TodoListIntent) {
        when (intent) {
            TodoListIntent.Shown -> startSyncTimer()
            TodoListIntent.Hidden -> syncTimer?.cancel()
            is TodoListIntent.EditNewTitle -> reduce(TodoListResult.NewTitleEdited(intent.title))
            TodoListIntent.Add -> change(whenSaved = TodoListResult.Added) { addTodo(state.value.newTitle) }
            is TodoListIntent.Rename -> change { renameTodo(intent.id, intent.title) }
            is TodoListIntent.ToggleDone -> change { setTodoDone(intent.row.id, !intent.row.isDone) }
            is TodoListIntent.Delete -> change { deleteTodo(intent.id) }
            TodoListIntent.Refresh -> viewModelScope.launch { sync() }
            TodoListIntent.DismissProblem -> reduce(TodoListResult.ProblemDismissed)
        }
    }

    /** Syncs now and then every [syncInterval]. Hiding the screen stops the timer; a sync already running finishes. */
    private fun startSyncTimer() {
        syncTimer?.cancel()
        syncTimer = viewModelScope.launch {
            while (true) {
                viewModelScope.launch { sync() }
                delay(syncInterval)
            }
        }
    }

    private suspend fun sync() {
        reduce(TodoListResult.SyncStarted)
        val reachedServer = try {
            syncTodos()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        reduce(TodoListResult.SyncFinished(reachedServer))
    }

    /**
     * Runs a change on the device. It is saved before any sync, so a failed sync never undoes it; then it syncs to
     * send the change right away.
     */
    private fun change(whenSaved: TodoListResult? = null, action: suspend () -> Unit) {
        viewModelScope.launch {
            reduce(TodoListResult.ChangeStarted)
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reduce(TodoListResult.ChangeFailed(problemFor(e)))
                return@launch
            }
            whenSaved?.let(::reduce)
            sync()
        }
    }

    private fun reduce(result: TodoListResult) {
        _state.update { TodoListReducer.reduce(it, result) }
    }

    private fun problemFor(error: Exception): TodoListState.Problem = when (error) {
        is TodoError.InvalidTitle -> TodoListState.Problem.InvalidTitle
        is TodoError.NotFound -> TodoListState.Problem.NotFound
        else -> TodoListState.Problem.Failed
    }
}
