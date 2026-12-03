package com.example.todo.domain;

/** The to-dos changed after the revision an app already has. */
public final class GetChanges {

    private final TodoStore store;

    public GetChanges(TodoStore store) {
        this.store = store;
    }

    public Changes execute(long since) {
        return store.changesSince(since);
    }
}
