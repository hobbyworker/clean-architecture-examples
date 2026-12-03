package com.example.todo.presentation

import java.util.UUID

/** Everything the to-do screen shows, in one immutable value. The screen draws it and nothing else. */
data class TodoListState(
    val rows: List<Row> = emptyList(),
    val newTitle: String = "",
    val problem: Problem? = null,
    /**
     * The last sync could not reach the server. Changes stay on the device; the next sync sends them.
     * This is a state to show quietly, not a problem to interrupt the user with.
     */
    val isOffline: Boolean = false,
    val isSyncing: Boolean = false,
) {
    /** One row of the list: only what the screen shows. */
    data class Row(val id: UUID, val title: String, val isDone: Boolean)

    /** What went wrong with something the user did, for the screen to put into words. */
    enum class Problem { InvalidTitle, NotFound, Failed }
}
