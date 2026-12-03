package com.example.todo.data

import com.example.todo.data.local.TodoLocalDataSource
import com.example.todo.data.remote.RemoteChanges
import com.example.todo.data.remote.TodoRemoteDataSource
import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import com.example.todo.domain.TodoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * [TodoRepository] with the device database as the source of truth.
 *
 * The screen reads only the local database and never waits for the server. [sync] sends the pending changes, at most
 * [PUSH_LIMIT] in one push, then brings in the changes other devices made (spec/README.md, Sync). Only one sync runs
 * at a time: a call that comes while one runs waits for that one. While a sync waits for the server, [save] can still
 * run; the pending marks then keep the new change safe for the next sync.
 */
class OfflineFirstTodoRepository(
    private val local: TodoLocalDataSource,
    private val remote: TodoRemoteDataSource,
) : TodoRepository {
    // A sync runs in the repository's own scope, so it finishes even when the screen that asked for it goes away.
    private val scope = CoroutineScope(SupervisorJob())
    private val lock = Mutex()
    private var running: Deferred<Unit>? = null

    override fun observeTodos(): Flow<List<Todo>> = local.observe()

    override suspend fun todo(id: UUID): Todo? = local.todo(id)

    override suspend fun save(todo: Todo) = local.save(todo)

    override suspend fun sync() {
        val sync = lock.withLock {
            running?.takeIf { it.isActive } ?: scope.async { pushThenPull() }.also { running = it }
        }
        sync.await()
    }

    private suspend fun pushThenPull() {
        // Each batch loses its marks as soon as the server has it, so a failure halfway leaves only the rest pending.
        for (batch in local.pending().chunked(PUSH_LIMIT)) {
            fromServer { remote.push(batch) }
            local.clearPending(batch)
        }

        val cursor = local.cursor()
        val changes = fromServer { remote.changes(since = cursor) }
        local.apply(changes.todos, changes.latestRevision)
    }

    /** Whatever goes wrong on the way to the server is a failed sync; the marks and the cursor stay as they were. */
    private inline fun fromServer(call: () -> RemoteChanges): RemoteChanges =
        try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: TodoError.SyncFailed) {
            throw e
        } catch (e: Exception) {
            throw TodoError.SyncFailed(e)
        }

    private companion object {
        /** The most to-dos one push may carry: the server's limit (`maxItems` of `changes` in spec/openapi.yaml). */
        const val PUSH_LIMIT = 500
    }
}
