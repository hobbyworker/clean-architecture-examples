package com.example.todo.domain;

import java.util.List;

/** To-dos and the latest revision on the server, read together so an app never skips a change. */
public record Changes(List<Todo> todos, long latestRevision) {

    public Changes {
        todos = List.copyOf(todos);
    }
}
