package com.example.todo.data

import com.example.todo.data.remote.RemoteChanges
import com.example.todo.data.remote.TodoRemoteDataSource
import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The server rules of spec/README.md, in memory: each accepted change gets the next revision and replaces the to-do
 * with the same id, so the change received last wins, and a push carries at most 500 to-dos. Tests can take it
 * offline, make the next pull fail, do something while a push is on its way, and see the size of every push.
 */
class FakeTodoServer : TodoRemoteDataSource {
    private val lock = Mutex()
    private val stored = mutableMapOf<UUID, Pair<Todo, Long>>()
    private var latestRevision = 0L
    private val sizes = CopyOnWriteArrayList<Int>()

    @Volatile var reachable = true

    /** How many to-dos each push that reached the server carried, in order. */
    val pushSizes: List<Int> get() = sizes.toList()

    @Volatile private var failNextPull = false

    @Volatile private var duringNextPush: (suspend () -> Unit)? = null

    /** The next [changes] fails once, as if the connection dropped halfway through a sync. */
    fun failNextPullOnce() {
        failNextPull = true
    }

    /** Runs [action] while the next push is on its way, before the server stores it. */
    fun onNextPush(action: suspend () -> Unit) {
        duringNextPush = action
    }

    suspend fun todo(id: UUID): Todo? = lock.withLock { stored[id]?.first }

    override suspend fun push(todos: List<Todo>): RemoteChanges {
        if (!reachable) throw IOException("The server cannot be reached.")
        sizes += todos.size
        // Like a real server: more than 500 in one push is refused (400), and nothing of it is stored.
        if (todos.size > 500) throw TodoError.SyncFailed()
        duringNextPush?.let { action ->
            duringNextPush = null
            action()
        }
        return lock.withLock {
            for (todo in todos) {
                latestRevision += 1
                stored[todo.id] = todo to latestRevision
            }
            RemoteChanges(todos, latestRevision)
        }
    }

    override suspend fun changes(since: Long): RemoteChanges {
        if (!reachable) throw IOException("The server cannot be reached.")
        if (failNextPull) {
            failNextPull = false
            throw IOException("The connection was lost.")
        }
        return lock.withLock {
            val later = stored.values.filter { (_, revision) -> revision > since }.sortedBy { (_, revision) -> revision }
            RemoteChanges(later.map { (todo, _) -> todo }, latestRevision)
        }
    }
}
