package com.example.todo.presentation

import com.example.todo.domain.AddTodo
import com.example.todo.domain.DeleteTodo
import com.example.todo.domain.ObserveTodos
import com.example.todo.domain.RenameTodo
import com.example.todo.domain.SetTodoDone
import com.example.todo.domain.SyncTodos
import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import com.example.todo.presentation.TodoListState.Problem
import com.example.todo.testing.FakeTodoRepository
import com.example.todo.testing.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.UUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The screen state against an in-memory repository: the intents go in, and each test reads the one state that comes
 * out. The view model's coroutines run on a test dispatcher with a virtual clock.
 */
@OptIn(ExperimentalCoroutinesApi::class) // the test dispatchers of kotlinx-coroutines-test
class TodoListViewModelTest {
    private val repository = FakeTodoRepository()
    private val clock = TestClock()

    @BeforeTest
    fun useTestMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    private fun makeViewModel() = TodoListViewModel(
        observeTodos = ObserveTodos(repository),
        addTodo = AddTodo(repository, clock::now, UUID::randomUUID),
        renameTodo = RenameTodo(repository, clock::now),
        setTodoDone = SetTodoDone(repository, clock::now),
        deleteTodo = DeleteTodo(repository, clock::now),
        syncTodos = SyncTodos(repository),
        syncInterval = 60.seconds,
    )

    @Test
    fun addingShowsTheRowClearsTheFieldAndSyncs() = runTest {
        val viewModel = makeViewModel()

        viewModel.onIntent(TodoListIntent.EditNewTitle("  Buy milk "))
        viewModel.onIntent(TodoListIntent.Add)

        val state = viewModel.state.value
        assertEquals(listOf("Buy milk"), state.rows.map { it.title })
        assertEquals("", state.newTitle)
        assertNull(state.problem)
        assertTrue(repository.syncCount >= 1)
    }

    @Test
    fun aBlankTitleIsAProblemAndKeepsTheField() = runTest {
        val viewModel = makeViewModel()

        viewModel.onIntent(TodoListIntent.EditNewTitle("   "))
        viewModel.onIntent(TodoListIntent.Add)

        assertEquals(Problem.InvalidTitle, viewModel.state.value.problem)
        assertEquals("   ", viewModel.state.value.newTitle)
        assertEquals(0, repository.count)
    }

    @Test
    fun aFailedSyncKeepsTheChangeAndShowsOffline() = runTest {
        val viewModel = makeViewModel()
        repository.failSync(TodoError.SyncFailed())

        viewModel.onIntent(TodoListIntent.EditNewTitle("Buy milk"))
        viewModel.onIntent(TodoListIntent.Add)

        val state = viewModel.state.value
        assertTrue(state.isOffline)
        assertNull(state.problem)
        assertEquals("", state.newTitle)
        assertEquals(1, repository.count)

        repository.failSync(null)
        viewModel.onIntent(TodoListIntent.Refresh)
        assertFalse(viewModel.state.value.isOffline)
    }

    @Test
    fun doneAndDeleteFollowTheRepository() = runTest {
        val todo = Todo(UUID.randomUUID(), "Buy milk", isDone = false, updatedAt = clock.now(), deleted = false)
        repository.save(todo)
        val viewModel = makeViewModel()

        assertEquals(1, viewModel.state.value.rows.size)
        viewModel.onIntent(TodoListIntent.ToggleDone(viewModel.state.value.rows.single()))
        assertTrue(viewModel.state.value.rows.single().isDone)

        viewModel.onIntent(TodoListIntent.Delete(todo.id))
        assertTrue(viewModel.state.value.rows.isEmpty())
    }

    @Test
    fun renamingAMissingTodoIsNotFound() = runTest {
        val viewModel = makeViewModel()

        viewModel.onIntent(TodoListIntent.Rename(UUID.randomUUID(), "Anything"))

        assertEquals(Problem.NotFound, viewModel.state.value.problem)
    }

    @Test
    fun whileShownItSyncsAtOnceAndEveryInterval() = runTest {
        val viewModel = makeViewModel()

        viewModel.onIntent(TodoListIntent.Shown)
        runCurrent()
        assertEquals(1, repository.syncCount)
        advanceTimeBy(60.seconds)
        runCurrent()
        assertEquals(2, repository.syncCount)

        viewModel.onIntent(TodoListIntent.Hidden)
        advanceTimeBy(120.seconds)
        runCurrent()
        assertEquals(2, repository.syncCount)
    }

    @Test
    fun theReducerMakesEachStateFromTheLastOne() {
        val states = listOf(
            TodoListResult.NewTitleEdited("Buy milk"),
            TodoListResult.ChangeFailed(Problem.InvalidTitle),
            TodoListResult.SyncStarted,
            TodoListResult.SyncFinished(reachedServer = false),
        ).runningFold(TodoListState(), TodoListReducer::reduce)

        assertEquals(TodoListState(newTitle = "Buy milk", problem = Problem.InvalidTitle, isSyncing = true), states[3])
        assertEquals(TodoListState(newTitle = "Buy milk", problem = Problem.InvalidTitle, isOffline = true), states[4])
    }
}
