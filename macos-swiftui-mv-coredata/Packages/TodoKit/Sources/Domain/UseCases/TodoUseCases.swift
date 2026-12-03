import Foundation

// The use cases of spec/README.md, one action each. The clock and new ids are passed in by the composition
// root, so the domain has no hidden inputs and the tests can fix them.

public struct ObserveTodos: Sendable {
    private let repository: any TodoRepository

    public init(repository: any TodoRepository) {
        self.repository = repository
    }

    public func callAsFunction() -> AsyncStream<[Todo]> {
        repository.observeTodos()
    }
}

public struct AddTodo: Sendable {
    private let repository: any TodoRepository
    private let now: @Sendable () -> Date
    private let newID: @Sendable () -> UUID

    public init(repository: any TodoRepository, now: @escaping @Sendable () -> Date, newID: @escaping @Sendable () -> UUID) {
        self.repository = repository
        self.now = now
        self.newID = newID
    }

    @discardableResult
    public func callAsFunction(title: String) async throws -> Todo {
        let todo = Todo(id: newID(), title: try TodoTitle.normalize(title), isDone: false, updatedAt: now(), deleted: false)
        try await repository.save(todo)
        return todo
    }
}

public struct RenameTodo: Sendable {
    private let repository: any TodoRepository
    private let now: @Sendable () -> Date

    public init(repository: any TodoRepository, now: @escaping @Sendable () -> Date) {
        self.repository = repository
        self.now = now
    }

    public func callAsFunction(id: UUID, title: String) async throws {
        let title = try TodoTitle.normalize(title)
        var todo = try await existing(id, in: repository)
        todo.title = title
        todo.updatedAt = now()
        try await repository.save(todo)
    }
}

public struct SetTodoDone: Sendable {
    private let repository: any TodoRepository
    private let now: @Sendable () -> Date

    public init(repository: any TodoRepository, now: @escaping @Sendable () -> Date) {
        self.repository = repository
        self.now = now
    }

    public func callAsFunction(id: UUID, isDone: Bool) async throws {
        var todo = try await existing(id, in: repository)
        todo.isDone = isDone
        todo.updatedAt = now()
        try await repository.save(todo)
    }
}

public struct DeleteTodo: Sendable {
    private let repository: any TodoRepository
    private let now: @Sendable () -> Date

    public init(repository: any TodoRepository, now: @escaping @Sendable () -> Date) {
        self.repository = repository
        self.now = now
    }

    public func callAsFunction(id: UUID) async throws {
        var todo = try await existing(id, in: repository)
        todo.deleted = true
        todo.updatedAt = now()
        try await repository.save(todo)
    }
}

public struct SyncTodos: Sendable {
    private let repository: any TodoRepository

    public init(repository: any TodoRepository) {
        self.repository = repository
    }

    public func callAsFunction() async throws {
        try await repository.sync()
    }
}

/// A to-do the user can still change: it exists and is not deleted.
private func existing(_ id: UUID, in repository: any TodoRepository) async throws -> Todo {
    guard let todo = try await repository.todo(id: id), !todo.deleted else { throw TodoError.notFound }
    return todo
}
