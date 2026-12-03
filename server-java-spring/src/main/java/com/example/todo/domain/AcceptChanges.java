package com.example.todo.domain;

import java.util.List;

/** Store the to-dos an app sends. The change the server receives last wins, so there is no merging here. */
public final class AcceptChanges {

    private final TodoStore store;

    public AcceptChanges(TodoStore store) {
        this.store = store;
    }

    public Changes execute(List<TodoChange> changes) {
        // Check every title before storing anything: one invalid to-do rejects the whole request.
        List<TodoChange> normalized = changes.stream()
                .map(change -> change.withTitle(TodoTitle.normalize(change.title())))
                .toList();
        return store.apply(normalized);
    }
}
