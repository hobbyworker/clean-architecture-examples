package com.example.todo.presentation

import java.util.UUID

/** What the user does, or what happens to the screen. The screen sends these to the view model and nothing else. */
sealed interface TodoListIntent {
    /** The screen came to the front: sync now and every minute while it stays there. */
    data object Shown : TodoListIntent

    /** The screen left the front: stop the minutely sync. */
    data object Hidden : TodoListIntent

    data class EditNewTitle(val title: String) : TodoListIntent

    data object Add : TodoListIntent

    data class Rename(val id: UUID, val title: String) : TodoListIntent

    data class ToggleDone(val row: TodoListState.Row) : TodoListIntent

    data class Delete(val id: UUID) : TodoListIntent

    /** Pulled the list down: sync now. */
    data object Refresh : TodoListIntent

    data object DismissProblem : TodoListIntent
}
