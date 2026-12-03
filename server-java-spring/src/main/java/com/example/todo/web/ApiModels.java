package com.example.todo.web;

import java.util.List;

/** The bodies the routes answer with (Todo and Changes in openapi.yaml). A push is read by {@link ApiMapper}. */
public final class ApiModels {

    private ApiModels() {
    }

    public record TodoBody(String id, String title, boolean isDone, String updatedAt, boolean deleted, long revision) {
    }

    public record ChangesBody(List<TodoBody> changes, long latestRevision) {
    }

    public record HealthBody(String status) {
    }

    public record ErrorBody(ErrorDetail error) {
    }

    public record ErrorDetail(String code, String message) {
    }

    /** The answer to a path or method the API does not have, the same as from the other servers. */
    public record DetailBody(String detail) {
    }
}
