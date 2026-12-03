package com.example.todo.domain;

/** A title that is empty after trimming, or longer than 200 code points. */
public final class InvalidTitle extends TodoError {

    public InvalidTitle(String message) {
        super(message);
    }
}
