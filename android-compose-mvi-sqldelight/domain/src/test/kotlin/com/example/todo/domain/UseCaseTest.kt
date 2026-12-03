package com.example.todo.domain

import com.example.todo.testing.FakeTodoRepository
import com.example.todo.testing.TestClock
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The use cases against an in-memory repository. The clock and the new ids are fixed by the test. */
class UseCaseTest {
    private val repository = FakeTodoRepository()
    private val clock = TestClock(start = Instant.EPOCH)

    @Test
    fun addTodoSavesTheTrimmedTitleWithTheGivenIdAndTime() = runTest {
        val id = UUID.randomUUID()
        val add = AddTodo(repository, clock::now) { id }

        val todo = add("  Buy milk ")

        assertEquals(Todo(id, "Buy milk", isDone = false, updatedAt = Instant.ofEpochSecond(1), deleted = false), todo)
        assertEquals(todo, repository.stored(id))
    }

    @Test
    fun addTodoWithABlankTitleSavesNothing() = runTest {
        val add = AddTodo(repository, clock::now, UUID::randomUUID)

        assertFailsWith<TodoError.InvalidTitle> { add("  ") }
        assertEquals(0, repository.count)
    }

    @Test
    fun eachChangeMovesUpdatedAtForward() = runTest {
        val todo = AddTodo(repository, clock::now, UUID::randomUUID)("Buy milk")

        RenameTodo(repository, clock::now)(todo.id, "Buy oat milk")
        SetTodoDone(repository, clock::now)(todo.id, isDone = true)
        DeleteTodo(repository, clock::now)(todo.id)

        val stored = assertNotNull(repository.stored(todo.id))
        assertEquals("Buy oat milk", stored.title)
        assertTrue(stored.isDone)
        assertTrue(stored.deleted)
        assertEquals(Instant.ofEpochSecond(4), stored.updatedAt)
    }

    @Test
    fun aMissingOrDeletedTodoIsNotFound() = runTest {
        val rename = RenameTodo(repository, clock::now)
        assertFailsWith<TodoError.NotFound> { rename(UUID.randomUUID(), "Anything") }

        val todo = AddTodo(repository, clock::now, UUID::randomUUID)("Buy milk")
        DeleteTodo(repository, clock::now)(todo.id)
        assertFailsWith<TodoError.NotFound> { rename(todo.id, "Anything") }
    }

    @Test
    fun renameChecksTheTitleFirst() = runTest {
        val todo = AddTodo(repository, clock::now, UUID::randomUUID)("Buy milk")

        assertFailsWith<TodoError.InvalidTitle> { RenameTodo(repository, clock::now)(todo.id, "\n") }
        assertEquals("Buy milk", repository.stored(todo.id)?.title)
    }
}
