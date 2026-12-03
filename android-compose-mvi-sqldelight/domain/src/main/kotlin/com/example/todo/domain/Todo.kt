package com.example.todo.domain

import java.time.Instant
import java.util.UUID

/** A to-do (spec/README.md). A plain value: it knows nothing about the screen, the database, or the server. */
data class Todo(
    val id: UUID,
    val title: String,
    val isDone: Boolean,
    /** Set each time the user changes the to-do. Orders the list; conflicts are decided by the server instead. */
    val updatedAt: Instant,
    /** Deleting marks the to-do instead of removing it, so the deletion can reach the other devices. */
    val deleted: Boolean,
)
