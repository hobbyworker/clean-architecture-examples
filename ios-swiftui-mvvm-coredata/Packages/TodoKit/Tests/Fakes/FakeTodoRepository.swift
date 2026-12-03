import Foundation
import Domain

/// `TodoRepository` in memory, for testing the use cases and the screen state without a database or server.
public actor FakeTodoRepository: TodoRepository {
    private var todos: [UUID: Todo] = [:]
    private var observers: [UUID: AsyncStream<[Todo]>.Continuation] = [:]
    private var syncError: TodoError?
    public private(set) var syncCount = 0

    public init(todos: [Todo] = []) {
        for todo in todos { self.todos[todo.id] = todo }
    }

    /// Every later `sync()` throws `error`; `nil` makes it succeed again.
    public func failSync(with error: TodoError?) {
        syncError = error
    }

    public func stored(_ id: UUID) -> Todo? {
        todos[id]
    }

    public var count: Int {
        todos.count
    }

    public nonisolated func observeTodos() -> AsyncStream<[Todo]> {
        let (stream, continuation) = AsyncStream.makeStream(of: [Todo].self, bufferingPolicy: .bufferingNewest(1))
        Task { await self.register(continuation) }
        return stream
    }

    public func todo(id: UUID) -> Todo? {
        todos[id]
    }

    public func save(_ todo: Todo) {
        todos[todo.id] = todo
        for observer in observers.values { observer.yield(visible) }
    }

    public func sync() throws {
        syncCount += 1
        if let syncError { throw syncError }
    }

    private var visible: [Todo] {
        todos.values.filter { !$0.deleted }.sorted { $0.updatedAt > $1.updatedAt }
    }

    private func register(_ continuation: AsyncStream<[Todo]>.Continuation) {
        let key = UUID()
        observers[key] = continuation
        continuation.onTermination = { _ in Task { await self.unregister(key) } }
        continuation.yield(visible)
    }

    private func unregister(_ key: UUID) {
        observers[key] = nil
    }
}
