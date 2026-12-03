package com.example.todo.domain

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

// The use cases of spec/README.md, one action each. The clock and new ids are passed in by the composition root,
// so the domain has no hidden inputs and the tests can fix them.

class ObserveTodos(private val repository: TodoRepository) {
    operator fun invoke(): Flow<List<Todo>> = repository.observeTodos()
}

class AddTodo(
    private val repository: TodoRepository,
    private val now: () -> Instant,
    private val newId: () -> UUID,
) {
    suspend operator fun invoke(title: String): Todo {
        val todo = Todo(id = newId(), title = TodoTitle.normalize(title), isDone = false, updatedAt = now(), deleted = false)
        repository.save(todo)
        return todo
    }
}

class RenameTodo(private val repository: TodoRepository, private val now: () -> Instant) {
    suspend operator fun invoke(id: UUID, title: String) {
        val normalized = TodoTitle.normalize(title)
        repository.save(repository.existing(id).copy(title = normalized, updatedAt = now()))
    }
}

class SetTodoDone(private val repository: TodoRepository, private val now: () -> Instant) {
    suspend operator fun invoke(id: UUID, isDone: Boolean) {
        repository.save(repository.existing(id).copy(isDone = isDone, updatedAt = now()))
    }
}

class DeleteTodo(private val repository: TodoRepository, private val now: () -> Instant) {
    suspend operator fun invoke(id: UUID) {
        repository.save(repository.existing(id).copy(deleted = true, updatedAt = now()))
    }
}

class SyncTodos(private val repository: TodoRepository) {
    suspend operator fun invoke() = repository.sync()
}

/** A to-do the user can still change: it exists and is not deleted. */
private suspend fun TodoRepository.existing(id: UUID): Todo =
    todo(id)?.takeUnless { it.deleted } ?: throw TodoError.NotFound()
