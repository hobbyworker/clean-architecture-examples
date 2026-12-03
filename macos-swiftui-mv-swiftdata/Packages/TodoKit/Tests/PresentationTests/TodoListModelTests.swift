import Foundation
import Testing
import Domain
import Presentation
import Fakes

/// The shared model against an in-memory repository: what the items show, which failure each action throws,
/// and that every change is followed by a sync.
@MainActor
struct TodoListModelTests {
    let repository = FakeTodoRepository()
    let clock = TestClock()

    func makeModel() -> TodoListModel {
        TodoListModel(
            observeTodos: ObserveTodos(repository: repository),
            addTodo: AddTodo(repository: repository, now: clock.now, newID: UUID.init),
            renameTodo: RenameTodo(repository: repository, now: clock.now),
            setTodoDone: SetTodoDone(repository: repository, now: clock.now),
            deleteTodo: DeleteTodo(repository: repository, now: clock.now),
            syncTodos: SyncTodos(repository: repository),
            syncInterval: .seconds(3600)
        )
    }

    @Test func addingShowsTheItemAndSyncs() async throws {
        let model = makeModel()
        let running = Task { await model.run() }
        defer { running.cancel() }

        try await model.add(title: "  Buy milk ")

        #expect(await eventually { model.items.map(\.title) == ["Buy milk"] })
        #expect(await eventually { await repository.syncCount >= 1 })
    }

    @Test func aBlankTitleFailsAndSavesNothing() async {
        let model = makeModel()

        await #expect(throws: TodoListModel.Failure.invalidTitle) {
            try await model.add(title: "   ")
        }
        #expect(await repository.count == 0)
    }

    @Test func aFailedSyncKeepsTheChangeAndShowsOffline() async throws {
        let model = makeModel()
        await repository.failSync(with: .syncFailed)

        try await model.add(title: "Buy milk")

        #expect(await eventually { model.isOffline })
        #expect(await repository.count == 1)

        await repository.failSync(with: nil)
        await model.sync()
        #expect(!model.isOffline)
    }

    @Test func doneAndDeleteFollowTheRepository() async throws {
        let todo = Todo(id: UUID(), title: "Buy milk", isDone: false, updatedAt: clock.now(), deleted: false)
        await repository.save(todo)
        let model = makeModel()
        let running = Task { await model.run() }
        defer { running.cancel() }

        #expect(await eventually { model.items.count == 1 })
        try await model.toggleDone(model.items[0])
        #expect(await eventually { model.items.first?.isDone == true })

        try await model.delete(todo.id)
        #expect(await eventually { model.items.isEmpty })
    }

    @Test func renamingAMissingTodoIsNotFound() async {
        let model = makeModel()

        await #expect(throws: TodoListModel.Failure.notFound) {
            try await model.rename(UUID(), to: "Anything")
        }
    }
}

/// Waits until `condition` holds, for up to two seconds: the items and the sync follow the change asynchronously.
@MainActor
func eventually(_ condition: () async -> Bool) async -> Bool {
    let deadline = ContinuousClock.now + .seconds(2)
    while ContinuousClock.now < deadline {
        if await condition() { return true }
        try? await Task.sleep(for: .milliseconds(10))
    }
    return await condition()
}
