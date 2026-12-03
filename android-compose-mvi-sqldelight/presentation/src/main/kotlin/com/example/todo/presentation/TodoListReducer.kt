package com.example.todo.presentation

import com.example.todo.domain.Todo

/** What the view model learned, as the reducer sees it: the outcome of an intent, or a new list from the database. */
internal sealed interface TodoListResult {
    data class TodosChanged(val todos: List<Todo>) : TodoListResult

    data class NewTitleEdited(val title: String) : TodoListResult

    /** A change is about to be saved, so the last problem no longer applies. */
    data object ChangeStarted : TodoListResult

    data object Added : TodoListResult

    data class ChangeFailed(val problem: TodoListState.Problem) : TodoListResult

    data object SyncStarted : TodoListResult

    data class SyncFinished(val reachedServer: Boolean) : TodoListResult

    data object ProblemDismissed : TodoListResult
}

/** The only place a new state is made: a pure function of the last state and what happened. */
internal object TodoListReducer {
    fun reduce(state: TodoListState, result: TodoListResult): TodoListState = when (result) {
        is TodoListResult.TodosChanged -> state.copy(rows = result.todos.map { TodoListState.Row(it.id, it.title, it.isDone) })
        is TodoListResult.NewTitleEdited -> state.copy(newTitle = result.title)
        TodoListResult.ChangeStarted -> state.copy(problem = null)
        TodoListResult.Added -> state.copy(newTitle = "")
        is TodoListResult.ChangeFailed -> state.copy(problem = result.problem)
        TodoListResult.SyncStarted -> state.copy(isSyncing = true)
        is TodoListResult.SyncFinished -> state.copy(isSyncing = false, isOffline = !result.reachedServer)
        TodoListResult.ProblemDismissed -> state.copy(problem = null)
    }
}
