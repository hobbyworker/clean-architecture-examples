import Foundation
import SwiftData
import Domain

/// `TodoLocalDataSource` on SwiftData.
///
/// A model actor does all the work on its own `ModelContext`, and only `Todo` values leave it: `@Model` objects
/// never cross an actor or a layer. Writes and the lists sent to observers happen on the same actor, so an
/// observer never receives an older list after a newer one, and the screen needs no `@Query` to follow the store.
@ModelActor
public actor SwiftDataTodoLocalDataSource: TodoLocalDataSource {
    private var observers: [UUID: AsyncStream<[Todo]>.Continuation] = [:]

    /// A store in a file, kept between launches.
    public init(storeURL: URL) throws {
        let configuration = ModelConfiguration(schema: TodoStoreModel.schema, url: storeURL)
        self.init(modelContainer: try ModelContainer(for: TodoStoreModel.schema, configurations: configuration))
    }

    /// A store in memory, for tests and previews. Each one is its own store.
    public static func inMemory() throws -> SwiftDataTodoLocalDataSource {
        let configuration = ModelConfiguration(schema: TodoStoreModel.schema, isStoredInMemoryOnly: true)
        return SwiftDataTodoLocalDataSource(modelContainer: try ModelContainer(for: TodoStoreModel.schema, configurations: configuration))
    }

    public nonisolated func observe() -> AsyncStream<[Todo]> {
        let (stream, continuation) = AsyncStream.makeStream(of: [Todo].self, bufferingPolicy: .bufferingNewest(1))
        Task { await self.register(continuation) }
        return stream
    }

    public func todo(id: UUID) throws -> Todo? {
        try record(id).map(TodoMapper.todo(from:))
    }

    public func save(_ todo: Todo) throws {
        if let record = try record(todo.id) {
            TodoMapper.write(todo, to: record)
            record.pending = true
        } else {
            modelContext.insert(TodoMapper.record(from: todo, pending: true))
        }
        try modelContext.save()
        try publish()
    }

    public func pending() throws -> [Todo] {
        try modelContext.fetch(FetchDescriptor<TodoRecord>(predicate: #Predicate { $0.pending }))
            .map(TodoMapper.todo(from:))
    }

    public func clearPending(_ sent: [Todo]) throws {
        for todo in sent {
            // A to-do changed again while it was being sent no longer matches what was sent: keep it pending.
            guard let record = try record(todo.id), TodoMapper.todo(from: record) == todo else { continue }
            record.pending = false
        }
        if modelContext.hasChanges { try modelContext.save() }
    }

    public func cursor() throws -> Int {
        try syncState()?.cursor ?? 0
    }

    public func apply(_ todos: [Todo], latestRevision: Int) throws {
        for todo in todos {
            if let record = try record(todo.id) {
                // A change made on this device and not yet sent wins: it will reach the server after this one.
                if record.pending { continue }
                TodoMapper.write(todo, to: record)
            } else {
                modelContext.insert(TodoMapper.record(from: todo, pending: false))
            }
        }
        if let state = try syncState() {
            state.cursor = latestRevision
        } else {
            modelContext.insert(SyncState(cursor: latestRevision))
        }
        try modelContext.save()
        try publish()
    }

    // MARK: - On the actor only

    private func register(_ continuation: AsyncStream<[Todo]>.Continuation) {
        let key = UUID()
        observers[key] = continuation
        continuation.onTermination = { _ in Task { await self.unregister(key) } }
        if let todos = try? visibleTodos() { continuation.yield(todos) }
    }

    private func unregister(_ key: UUID) {
        observers[key] = nil
    }

    private func publish() throws {
        let todos = try visibleTodos()
        for continuation in observers.values { continuation.yield(todos) }
    }

    private func visibleTodos() throws -> [Todo] {
        let descriptor = FetchDescriptor<TodoRecord>(
            predicate: #Predicate { !$0.removed },
            sortBy: [SortDescriptor(\.updatedAt, order: .reverse)]
        )
        return try modelContext.fetch(descriptor).map(TodoMapper.todo(from:))
    }

    private func record(_ id: UUID) throws -> TodoRecord? {
        var descriptor = FetchDescriptor<TodoRecord>(predicate: #Predicate { $0.id == id })
        descriptor.fetchLimit = 1
        return try modelContext.fetch(descriptor).first
    }

    private func syncState() throws -> SyncState? {
        var descriptor = FetchDescriptor<SyncState>()
        descriptor.fetchLimit = 1
        return try modelContext.fetch(descriptor).first
    }
}
