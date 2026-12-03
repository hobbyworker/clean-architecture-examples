package com.example.todo.domain

import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The port: what the use cases need from storage. The data layer implements it; the domain never knows how. */
interface TodoRepository {
    /** The to-dos that are not deleted, most recently changed first, sent again whenever they change. */
    fun observeTodos(): Flow<List<Todo>>

    /** The to-do with this id, deleted or not; null when there is none. */
    suspend fun todo(id: UUID): Todo?

    /** Saves the to-do on this device and marks it pending, so the next sync sends it. */
    suspend fun save(todo: Todo)

    /** Sends the pending changes, then brings in the changes other devices made. Throws [TodoError.SyncFailed]. */
    suspend fun sync()
}
