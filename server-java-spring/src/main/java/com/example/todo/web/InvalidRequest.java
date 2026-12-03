package com.example.todo.web;

/** A request that breaks openapi.yaml: 400 {@code invalid_request}. The message starts with where, as "body.changes.0.id". */
final class InvalidRequest extends RuntimeException {

    InvalidRequest(String where, String what) {
        super(where + ": " + what);
    }
}
