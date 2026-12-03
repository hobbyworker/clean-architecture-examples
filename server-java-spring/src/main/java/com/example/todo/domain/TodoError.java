package com.example.todo.domain;

/** Every error the domain throws. */
public abstract sealed class TodoError extends RuntimeException permits InvalidTitle {

    protected TodoError(String message) {
        super(message);
    }
}
