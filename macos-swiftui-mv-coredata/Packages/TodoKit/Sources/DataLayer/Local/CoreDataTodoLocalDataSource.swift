import CoreData
import Domain
import Synchronization

/// `TodoLocalDataSource` on Core Data.
///
/// One private-queue context does all the work, always inside `perform`, and only `Todo` values leave it:
/// managed objects never cross a thread or a layer. Writes and the lists sent to observers go through the
/// same queue, so an observer never receives an older list after a newer one.
public final class CoreDataTodoLocalDataSource: TodoLocalDataSource, Sendable {
    private let context: NSManagedObjectContext
    private let observers = Mutex<[UUID: AsyncStream<[Todo]>.Continuation]>([:])

    /// A store in a file, kept between launches.
    public convenience init(storeURL: URL) throws {
        try self.init(storeType: .sqlite, url: storeURL)
    }

    /// A store in memory, for tests and previews.
    public static func inMemory() throws -> CoreDataTodoLocalDataSource {
        try CoreDataTodoLocalDataSource(storeType: .inMemory, url: URL(fileURLWithPath: "/dev/null"))
    }

    private init(storeType: NSPersistentStore.StoreType, url: URL) throws {
        let coordinator = NSPersistentStoreCoordinator(managedObjectModel: TodoStoreModel.shared)
        _ = try coordinator.addPersistentStore(type: storeType, at: url)
        context = NSManagedObjectContext(.privateQueue)
        context.persistentStoreCoordinator = coordinator
    }

    public func observe() -> AsyncStream<[Todo]> {
        let (stream, continuation) = AsyncStream.makeStream(of: [Todo].self, bufferingPolicy: .bufferingNewest(1))
        let key = UUID()
        observers.withLock { $0[key] = continuation }
        continuation.onTermination = { [weak self] _ in
            self?.observers.withLock { _ = $0.removeValue(forKey: key) }
        }
        context.perform { [context] in
            if let todos = try? Self.visibleTodos(in: context) { continuation.yield(todos) }
        }
        return stream
    }

    public func todo(id: UUID) async throws -> Todo? {
        try await context.perform { [context] in
            try Self.record(id, in: context).map(TodoMapper.todo(from:))
        }
    }

    public func save(_ todo: Todo) async throws {
        try await context.perform { [context] in
            let record = try Self.record(todo.id, in: context) ?? Self.newRecord(in: context)
            TodoMapper.write(todo, to: record)
            record.pending = true
            try context.save()
            try self.publish(from: context)
        }
    }

    public func pending() async throws -> [Todo] {
        try await context.perform { [context] in
            let request = NSFetchRequest<TodoRecord>(entityName: "TodoRecord")
            request.predicate = NSPredicate(format: "pending == YES")
            return try context.fetch(request).map(TodoMapper.todo(from:))
        }
    }

    public func clearPending(_ sent: [Todo]) async throws {
        try await context.perform { [context] in
            for todo in sent {
                // A to-do changed again while it was being sent no longer matches what was sent: keep it pending.
                guard let record = try Self.record(todo.id, in: context), TodoMapper.todo(from: record) == todo else { continue }
                record.pending = false
            }
            if context.hasChanges { try context.save() }
        }
    }

    public func cursor() async throws -> Int {
        try await context.perform { [context] in
            Int(try Self.syncState(in: context)?.cursor ?? 0)
        }
    }

    public func apply(_ todos: [Todo], latestRevision: Int) async throws {
        try await context.perform { [context] in
            for todo in todos {
                let record = try Self.record(todo.id, in: context)
                // A change made on this device and not yet sent wins: it will reach the server after this one.
                if record?.pending == true { continue }
                let target = record ?? Self.newRecord(in: context)
                TodoMapper.write(todo, to: target)
                target.pending = false
            }
            let state = try Self.syncState(in: context)
                ?? NSEntityDescription.insertNewObject(forEntityName: "SyncState", into: context) as! SyncState
            state.cursor = Int64(latestRevision)
            try context.save()
            try self.publish(from: context)
        }
    }

    // MARK: - Inside the context's queue only

    private func publish(from context: NSManagedObjectContext) throws {
        let todos = try Self.visibleTodos(in: context)
        observers.withLock { observers in
            for continuation in observers.values { continuation.yield(todos) }
        }
    }

    private static func visibleTodos(in context: NSManagedObjectContext) throws -> [Todo] {
        let request = NSFetchRequest<TodoRecord>(entityName: "TodoRecord")
        request.predicate = NSPredicate(format: "removed == NO")
        request.sortDescriptors = [NSSortDescriptor(key: "updatedAt", ascending: false)]
        return try context.fetch(request).map(TodoMapper.todo(from:))
    }

    private static func record(_ id: UUID, in context: NSManagedObjectContext) throws -> TodoRecord? {
        let request = NSFetchRequest<TodoRecord>(entityName: "TodoRecord")
        request.predicate = NSPredicate(format: "id == %@", id as CVarArg)
        request.fetchLimit = 1
        return try context.fetch(request).first
    }

    private static func newRecord(in context: NSManagedObjectContext) -> TodoRecord {
        NSEntityDescription.insertNewObject(forEntityName: "TodoRecord", into: context) as! TodoRecord
    }

    private static func syncState(in context: NSManagedObjectContext) throws -> SyncState? {
        let request = NSFetchRequest<SyncState>(entityName: "SyncState")
        request.fetchLimit = 1
        return try context.fetch(request).first
    }
}
