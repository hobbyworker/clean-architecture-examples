package com.example.todo.data.local

import com.example.todo.domain.Todo
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The device database as the repository sees it: the to-dos, their pending marks, and the sync cursor. */
interface TodoLocalDataSource {
    /** The to-dos that are not deleted, most recently changed first, sent again after every write. */
    fun observe(): Flow<List<Todo>>

    suspend fun todo(id: UUID): Todo?

    /** Saves the to-do and marks it pending. */
    suspend fun save(todo: Todo)

    /** The to-dos marked pending, deleted ones included. */
    suspend fun pending(): List<Todo>

    /** Clears the pending mark of each sent to-do, unless it changed again while it was being sent. */
    suspend fun clearPending(sent: List<Todo>)

    /** The latest revision this device has brought in from the server. */
    suspend fun cursor(): Long

    /** Writes the to-dos from the server, except those pending on this device, then stores the new cursor. */
    suspend fun apply(todos: List<Todo>, latestRevision: Long)
}
