package com.example.todo.data.remote

import com.example.todo.data.TodoMapper
import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** [TodoRemoteDataSource] over HTTP: Retrofit and OkHttp, with JSON by kotlinx.serialization. */
class RetrofitTodoRemoteDataSource(baseUrl: String) : TodoRemoteDataSource {
    private val api: TodoApi = Retrofit.Builder()
        .baseUrl(baseUrl.trimEnd('/') + "/")
        .client(OkHttpClient())
        .addConverterFactory(TodoJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TodoApi::class.java)

    override suspend fun push(todos: List<Todo>): RemoteChanges =
        answer { api.push(PushDto(todos.map(TodoMapper::toDto))) }

    override suspend fun changes(since: Long): RemoteChanges = answer { api.changes(since) }

    /** No connection, an error status, or a body that is not the API's: each is a failed sync. */
    private inline fun answer(call: () -> ChangesDto): RemoteChanges =
        try {
            val body = call()
            RemoteChanges(body.changes.map(TodoMapper::toTodo), body.latestRevision)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw TodoError.SyncFailed(e)
        }
}
