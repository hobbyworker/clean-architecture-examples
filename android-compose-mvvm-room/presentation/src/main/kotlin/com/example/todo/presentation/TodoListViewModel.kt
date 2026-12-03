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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The screen state of the to-do list (MVVM): a few observable values and a method for each thing the user can do.
 * It calls only use cases and turns their results into values the screen draws. The screen decides nothing; the
 * words it shows for each problem live in the app module.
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
    /** One row of the list: only what the screen shows. */
    data class Row(val id: UUID, val title: String, val isDone: Boolean)

    /** What went wrong with something the user did, for the screen to put into words. */
    enum class Problem { InvalidTitle, NotFound, Failed }

    /** The list follows the database while the screen watches it, and a little longer, so a rotation does not restart it. */
    val rows: StateFlow<List<Row>> = observeTodos()
        .map { todos -> todos.map { Row(it.id, it.title, it.isDone) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _newTitle = MutableStateFlow("")
    val newTitle: StateFlow<String> = _newTitle.asStateFlow()

    private val _problem = MutableStateFlow<Problem?>(null)
    val problem: StateFlow<Problem?> = _problem.asStateFlow()

    /**
     * The last sync could not reach the server. Changes stay on the device; the next sync sends them.
     * This is a state to show quietly, not a problem to interrupt the user with.
     */
    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun updateNewTitle(title: String) {
        _newTitle.value = title
    }

    fun add() = change(action = { addTodo(_newTitle.value) }, whenSaved = { _newTitle.value = "" })

    fun rename(id: UUID, title: String) = change(action = { renameTodo(id, title) })

    fun toggleDone(row: Row) = change(action = { setTodoDone(row.id, !row.isDone) })

    fun delete(id: UUID) = change(action = { deleteTodo(id) })

    fun sync() {
        viewModelScope.launch { syncNow() }
    }

    fun dismissProblem() {
        _problem.value = null
    }

    /**
     * Syncs now and then every [syncInterval] until the caller is cancelled. The screen runs this while it is
     * started, so the app also syncs each time it comes back to the front.
     */
    suspend fun keepInSync() {
        while (true) {
            syncNow()
            delay(syncInterval)
        }
    }

    private suspend fun syncNow() {
        _isSyncing.value = true
        try {
            syncTodos()
            _isOffline.value = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _isOffline.value = true
        } finally {
            _isSyncing.value = false
        }
    }

    /**
     * Runs a change on the device. It is saved before any sync, so a failed sync never undoes it; then it syncs to
     * send the change right away.
     */
    private fun change(action: suspend () -> Unit, whenSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _problem.value = null
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _problem.value = problemFor(e)
                return@launch
            }
            whenSaved()
            syncNow()
        }
    }

    private fun problemFor(error: Exception): Problem = when (error) {
        is TodoError.InvalidTitle -> Problem.InvalidTitle
        is TodoError.NotFound -> Problem.NotFound
        else -> Problem.Failed
    }
}
