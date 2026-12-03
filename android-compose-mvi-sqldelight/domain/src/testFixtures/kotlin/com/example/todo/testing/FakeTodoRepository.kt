package com.example.todo.testing

import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import com.example.todo.domain.TodoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/** [TodoRepository] in memory, for testing the use cases and the screen state without a database or server. */
class FakeTodoRepository(todos: List<Todo> = emptyList()) : TodoRepository {
    private val todos = MutableStateFlow(todos.associateBy { it.id })
    private var syncError: TodoError? = null

    var syncCount = 0
        private set

    val count: Int get() = todos.value.size

    /** Every later [sync] throws [error]; null makes it succeed again. */
    fun failSync(error: TodoError?) {
        syncError = error
    }

    fun stored(id: UUID): Todo? = todos.value[id]

    override fun observeTodos(): Flow<List<Todo>> =
        todos.map { all -> all.values.filterNot { it.deleted }.sortedByDescending { it.updatedAt } }

    override suspend fun todo(id: UUID): Todo? = todos.value[id]

    override suspend fun save(todo: Todo) {
        todos.update { it + (todo.id to todo) }
    }

    override suspend fun sync() {
        syncCount += 1
        syncError?.let { throw it }
    }
}
