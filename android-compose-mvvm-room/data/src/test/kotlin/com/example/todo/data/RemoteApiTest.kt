package com.example.todo.data

import com.example.todo.data.remote.PushDto
import com.example.todo.data.remote.RemoteChanges
import com.example.todo.data.remote.RetrofitTodoRemoteDataSource
import com.example.todo.data.remote.TodoJson
import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import java.time.Instant
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * The HTTP side: the JSON the app sends matches spec/openapi.yaml, and the requests go where they should.
 * MockWebServer answers on this computer instead of a real server, so these tests need no network.
 */
class RemoteApiTest {
    private val todo = Todo(
        id = UUID.fromString("0B9C7E3A-2D4F-4B1C-9E8A-7F6D5C4B3A21"),
        title = "Buy milk",
        isDone = false,
        updatedAt = Instant.parse("2026-12-03T10:15:30.123Z"),
        deleted = false,
    )
    private val server = MockWebServer()
    private lateinit var remote: RetrofitTodoRemoteDataSource

    @BeforeTest
    fun start() {
        server.start()
        remote = RetrofitTodoRemoteDataSource(server.url("/").toString())
    }

    @AfterTest
    fun stop() {
        server.close()
    }

    @Test
    fun aTodoIsSentInTheApiForm() {
        val json = TodoJson.encodeToJsonElement(PushDto.serializer(), PushDto(listOf(TodoMapper.toDto(todo))))
        val change = json.jsonObject.getValue("changes").jsonArray.single().jsonObject

        assertEquals("0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21", change.getValue("id").jsonPrimitive.content)
        assertEquals("2026-12-03T10:15:30.123Z", change.getValue("updatedAt").jsonPrimitive.content)
        assertNull(change["revision"])
        assertEquals(setOf("id", "title", "isDone", "updatedAt", "deleted"), change.keys)
    }

    @Test
    fun pushPostsTheChangesAndReadsTheAnswer() = runTest {
        server.enqueue(
            MockResponse(
                body = """{"changes":[{"id":"0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21","title":"Buy milk","isDone":false,""" +
                    """"updatedAt":"2026-12-03T10:15:30.123Z","deleted":false,"revision":7}],"latestRevision":7}""",
            ),
        )

        val changes = remote.push(listOf(todo))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/todos/changes", request.target)
        assertEquals(RemoteChanges(listOf(todo), latestRevision = 7), changes)
    }

    @Test
    fun changesAsksForTheChangesAfterTheCursor() = runTest {
        server.enqueue(MockResponse(body = """{"changes":[],"latestRevision":3}"""))

        val changes = remote.changes(since = 3)

        assertEquals("/todos/changes?since=3", server.takeRequest().target)
        assertEquals(RemoteChanges(emptyList(), latestRevision = 3), changes)
    }

    @Test
    fun anErrorAnswerIsASyncFailure() = runTest {
        server.enqueue(MockResponse(code = 400, body = """{"error":{"code":"invalid_request","message":"bad"}}"""))

        assertFailsWith<TodoError.SyncFailed> { remote.changes(since = 0) }
    }
}
