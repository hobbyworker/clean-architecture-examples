package com.example.todo.data.remote

import com.example.todo.domain.Todo

/** What the server answers: to-dos and the latest revision on the server. */
data class RemoteChanges(val todos: List<Todo>, val latestRevision: Long)

/** The server API (spec/openapi.yaml) as the repository sees it. */
interface TodoRemoteDataSource {
    /** `POST /todos/changes`: send changed to-dos, whole. The server receives them in this order. */
    suspend fun push(todos: List<Todo>): RemoteChanges

    /** `GET /todos/changes?since=`: the to-dos changed after [revision], deleted ones included. */
    suspend fun changes(since: Long): RemoteChanges
}
