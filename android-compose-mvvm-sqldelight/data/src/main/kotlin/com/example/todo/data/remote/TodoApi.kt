package com.example.todo.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

// The API of spec/openapi.yaml: the routes as a Retrofit interface and the JSON models field for field.
// Only TodoMapper turns the models into domain values.

internal interface TodoApi {
    @POST("todos/changes")
    suspend fun push(@Body body: PushDto): ChangesDto

    @GET("todos/changes")
    suspend fun changes(@Query("since") since: Long): ChangesDto
}

@Serializable
internal data class TodoDto(
    val id: String,
    val title: String,
    val isDone: Boolean,
    val updatedAt: String,
    val deleted: Boolean,
    /** Given by the server. Null when an app sends the to-do, and then it is left out of the JSON. */
    val revision: Long? = null,
)

@Serializable
internal data class PushDto(val changes: List<TodoDto>)

@Serializable
internal data class ChangesDto(val changes: List<TodoDto>, val latestRevision: Long)

/** Values equal to their defaults (a null revision) are left out; keys the app does not know are skipped. */
internal val TodoJson = Json { ignoreUnknownKeys = true }
