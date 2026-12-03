package com.example.todo.domain;

import java.time.Instant;
import java.util.UUID;

/** A to-do as the server keeps it: the change plus the revision the server gave it (higher = received later). */
public record Todo(UUID id, String title, boolean isDone, Instant updatedAt, boolean deleted, long revision) {

    public static Todo of(TodoChange change, long revision) {
        return new Todo(change.id(), change.title(), change.isDone(), change.updatedAt(), change.deleted(), revision);
    }
}
