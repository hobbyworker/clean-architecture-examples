package com.example.todo.data

import com.example.todo.data.local.TodoEntity
import com.example.todo.data.remote.TodoDto
import com.example.todo.domain.Todo
import java.time.Instant
import java.time.format.DateTimeFormatterBuilder
import java.util.UUID

/**
 * Turns the three models of a to-do into one another: the database model ([TodoEntity]), the domain [Todo], and the
 * API model ([TodoDto]). Each stays in its own place; only this object knows all three.
 */
internal object TodoMapper {
    // Database model ↔ Todo

    fun toTodo(entity: TodoEntity) = Todo(
        id = UUID.fromString(entity.id),
        title = entity.title,
        isDone = entity.isDone,
        updatedAt = Instant.ofEpochMilli(entity.updatedAt),
        deleted = entity.deleted,
    )

    fun toEntity(todo: Todo, pending: Boolean) = TodoEntity(
        id = todo.id.toString(),
        title = todo.title,
        isDone = todo.isDone,
        updatedAt = todo.updatedAt.toEpochMilli(),
        deleted = todo.deleted,
        pending = pending,
    )

    // Todo ↔ API model

    fun toDto(todo: Todo) = TodoDto(
        id = todo.id.toString(), // UUID.toString() is lowercase, as the API wants
        title = todo.title,
        isDone = todo.isDone,
        updatedAt = timeFormat.format(todo.updatedAt),
        deleted = todo.deleted,
    )

    fun toTodo(dto: TodoDto) = Todo(
        id = UUID.fromString(dto.id),
        title = dto.title,
        isDone = dto.isDone,
        updatedAt = Instant.parse(dto.updatedAt),
        deleted = dto.deleted,
    )

    /** UTC with exactly three digits of milliseconds and a Z, the form the API uses: 2026-12-03T10:15:30.123Z. */
    private val timeFormat = DateTimeFormatterBuilder().appendInstant(3).toFormatter()
}
