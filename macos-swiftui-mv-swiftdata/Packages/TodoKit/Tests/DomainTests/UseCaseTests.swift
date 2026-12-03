import Foundation
import Testing
import Domain
import Fakes

/// The use cases against an in-memory repository. The clock and the new ids are fixed by the test.
struct UseCaseTests {
    let repository = FakeTodoRepository()
    let clock = TestClock(start: Date(timeIntervalSince1970: 0))

    @Test func addTodoSavesTheTrimmedTitleWithTheGivenIdAndTime() async throws {
        let id = UUID()
        let add = AddTodo(repository: repository, now: clock.now, newID: { id })

        let todo = try await add(title: "  Buy milk ")

        #expect(todo == Todo(id: id, title: "Buy milk", isDone: false, updatedAt: Date(timeIntervalSince1970: 1), deleted: false))
        #expect(await repository.stored(id) == todo)
    }

    @Test func addTodoWithABlankTitleSavesNothing() async {
        let add = AddTodo(repository: repository, now: clock.now, newID: UUID.init)
        await #expect(throws: TodoError.invalidTitle) { try await add(title: "  ") }
        #expect(await repository.count == 0)
    }

    @Test func eachChangeMovesUpdatedAtForward() async throws {
        let todo = try await AddTodo(repository: repository, now: clock.now, newID: UUID.init)(title: "Buy milk")

        try await RenameTodo(repository: repository, now: clock.now)(id: todo.id, title: "Buy oat milk")
        try await SetTodoDone(repository: repository, now: clock.now)(id: todo.id, isDone: true)
        try await DeleteTodo(repository: repository, now: clock.now)(id: todo.id)

        let stored = try #require(await repository.stored(todo.id))
        #expect(stored.title == "Buy oat milk")
        #expect(stored.isDone)
        #expect(stored.deleted)
        #expect(stored.updatedAt == Date(timeIntervalSince1970: 4))
    }

    @Test func aMissingOrDeletedTodoIsNotFound() async throws {
        let rename = RenameTodo(repository: repository, now: clock.now)
        await #expect(throws: TodoError.notFound) { try await rename(id: UUID(), title: "Anything") }

        let todo = try await AddTodo(repository: repository, now: clock.now, newID: UUID.init)(title: "Buy milk")
        try await DeleteTodo(repository: repository, now: clock.now)(id: todo.id)
        await #expect(throws: TodoError.notFound) { try await rename(id: todo.id, title: "Anything") }
    }

    @Test func renameChecksTheTitleFirst() async throws {
        let todo = try await AddTodo(repository: repository, now: clock.now, newID: UUID.init)(title: "Buy milk")
        await #expect(throws: TodoError.invalidTitle) {
            try await RenameTodo(repository: repository, now: clock.now)(id: todo.id, title: "\n")
        }
        #expect(await repository.stored(todo.id)?.title == "Buy milk")
    }
}
