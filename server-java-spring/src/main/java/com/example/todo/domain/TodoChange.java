package com.example.todo.domain;

import java.time.Instant;
import java.util.UUID;

/** A to-do as an app sends it. */
public record TodoChange(UUID id, String title, boolean isDone, Instant updatedAt, boolean deleted) {

    public TodoChange withTitle(String title) {
        return new TodoChange(id, title, isDone, updatedAt, deleted);
    }
}
