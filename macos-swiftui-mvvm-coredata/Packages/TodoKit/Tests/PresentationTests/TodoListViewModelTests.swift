import Foundation
import Testing
import Domain
import Presentation
import Fakes

/// The screen state against an in-memory repository: what the rows show, what a problem becomes,
/// and that every change is followed by a sync.
@MainActor
struct TodoListViewModelTests {
    let repository = FakeTodoRepository()
    let clock = TestClock()

    func makeViewModel() -> TodoListViewModel {
        TodoListViewModel(
            observeTodos: ObserveTodos(repository: repository),
            addTodo: AddTodo(repository: repository, now: clock.now, newID: UUID.init),
            renameTodo: RenameTodo(repository: repository, now: clock.now),
            setTodoDone: SetTodoDone(repository: repository, now: clock.now),
            deleteTodo: DeleteTodo(repository: repository, now: clock.now),
            syncTodos: SyncTodos(repository: repository),
            syncInterval: .seconds(3600)
        )
    }

    @Test func addingShowsTheRowClearsTheFieldAndSyncs() async {
        let viewModel = makeViewModel()
        let running = Task { await viewModel.run() }
        defer { running.cancel() }

        viewModel.newTitle = "  Buy milk "
        await viewModel.add()

        #expect(await eventually { viewModel.rows.map(\.title) == ["Buy milk"] })
        #expect(viewModel.newTitle.isEmpty)
        #expect(viewModel.problem == nil)
        #expect(await repository.syncCount >= 1)
    }

    @Test func aBlankTitleIsAProblemAndKeepsTheField() async {
        let viewModel = makeViewModel()
        viewModel.newTitle = "   "
        await viewModel.add()

        #expect(viewModel.problem == .invalidTitle)
        #expect(viewModel.newTitle == "   ")
        #expect(await repository.count == 0)
    }

    @Test func aFailedSyncKeepsTheChangeAndShowsOffline() async {
        let viewModel = makeViewModel()
        await repository.failSync(with: .syncFailed)
        viewModel.newTitle = "Buy milk"
        await viewModel.add()

        #expect(viewModel.isOffline)
        #expect(viewModel.problem == nil)
        #expect(viewModel.newTitle.isEmpty)
        #expect(await repository.count == 1)

        await repository.failSync(with: nil)
        await viewModel.sync()
        #expect(!viewModel.isOffline)
    }

    @Test func doneAndDeleteFollowTheRepository() async throws {
        let todo = Todo(id: UUID(), title: "Buy milk", isDone: false, updatedAt: clock.now(), deleted: false)
        await repository.save(todo)
        let viewModel = makeViewModel()
        let running = Task { await viewModel.run() }
        defer { running.cancel() }

        #expect(await eventually { viewModel.rows.count == 1 })
        await viewModel.toggleDone(viewModel.rows[0])
        #expect(await eventually { viewModel.rows.first?.isDone == true })

        await viewModel.delete(todo.id)
        #expect(await eventually { viewModel.rows.isEmpty })
    }

    @Test func renamingAMissingTodoIsNotFound() async {
        let viewModel = makeViewModel()
        await viewModel.rename(UUID(), to: "Anything")
        #expect(viewModel.problem == .notFound)
    }
}

/// Waits until `condition` holds, for up to two seconds: the rows follow the repository asynchronously.
@MainActor
func eventually(_ condition: () -> Bool) async -> Bool {
    let deadline = ContinuousClock.now + .seconds(2)
    while ContinuousClock.now < deadline {
        if condition() { return true }
        try? await Task.sleep(for: .milliseconds(10))
    }
    return condition()
}
