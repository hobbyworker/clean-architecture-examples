package com.example.todo.presentation

import com.example.todo.domain.AddTodo
import com.example.todo.domain.DeleteTodo
import com.example.todo.domain.ObserveTodos
import com.example.todo.domain.RenameTodo
import com.example.todo.domain.SetTodoDone
import com.example.todo.domain.SyncTodos
import com.example.todo.domain.Todo
import com.example.todo.domain.TodoError
import com.example.todo.testing.FakeTodoRepository
import com.example.todo.testing.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
 * The screen state against an in-memory repository: what the rows show, what a problem becomes, and that every
 * change is followed by a sync. The view model's coroutines run on a test dispatcher with a virtual clock.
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

    /** Collects the rows the way the screen does, so the list follows the repository. */
    private fun TestScope.watch(viewModel: TodoListViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.rows.collect {} }
    }

    @Test
    fun addingShowsTheRowClearsTheFieldAndSyncs() = runTest {
        val viewModel = makeViewModel()
        watch(viewModel)

        viewModel.updateNewTitle("  Buy milk ")
        viewModel.add()

        assertEquals(listOf("Buy milk"), viewModel.rows.value.map { it.title })
        assertEquals("", viewModel.newTitle.value)
        assertNull(viewModel.problem.value)
        assertTrue(repository.syncCount >= 1)
    }

    @Test
    fun aBlankTitleIsAProblemAndKeepsTheField() = runTest {
        val viewModel = makeViewModel()

        viewModel.updateNewTitle("   ")
        viewModel.add()

        assertEquals(TodoListViewModel.Problem.InvalidTitle, viewModel.problem.value)
        assertEquals("   ", viewModel.newTitle.value)
        assertEquals(0, repository.count)
    }

    @Test
    fun aFailedSyncKeepsTheChangeAndShowsOffline() = runTest {
        val viewModel = makeViewModel()
        repository.failSync(TodoError.SyncFailed())

        viewModel.updateNewTitle("Buy milk")
        viewModel.add()

        assertTrue(viewModel.isOffline.value)
        assertNull(viewModel.problem.value)
        assertEquals("", viewModel.newTitle.value)
        assertEquals(1, repository.count)

        repository.failSync(null)
        viewModel.sync()
        assertFalse(viewModel.isOffline.value)
    }

    @Test
    fun doneAndDeleteFollowTheRepository() = runTest {
        val todo = Todo(UUID.randomUUID(), "Buy milk", isDone = false, updatedAt = clock.now(), deleted = false)
        repository.save(todo)
        val viewModel = makeViewModel()
        watch(viewModel)

        assertEquals(1, viewModel.rows.value.size)
        viewModel.toggleDone(viewModel.rows.value.single())
        assertTrue(viewModel.rows.value.single().isDone)

        viewModel.delete(todo.id)
        assertTrue(viewModel.rows.value.isEmpty())
    }

    @Test
    fun renamingAMissingTodoIsNotFound() = runTest {
        val viewModel = makeViewModel()

        viewModel.rename(UUID.randomUUID(), "Anything")

        assertEquals(TodoListViewModel.Problem.NotFound, viewModel.problem.value)
    }

    @Test
    fun keepInSyncSyncsAtOnceAndThenEveryInterval() = runTest {
        val viewModel = makeViewModel()
        backgroundScope.launch { viewModel.keepInSync() }

        runCurrent()
        assertEquals(1, repository.syncCount)
        advanceTimeBy(60.seconds)
        runCurrent()
        assertEquals(2, repository.syncCount)
    }
}
