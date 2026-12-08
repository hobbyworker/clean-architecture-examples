import Foundation
import Domain

/// `TodoRepository` with the device database as the source of truth.
///
/// The screen reads only the local database and never waits for the server. `sync()` sends the pending
/// changes, at most `pushLimit` in one push, then brings in the changes other devices made (spec/README.md,
/// Sync). Only one sync runs at a time: a second call joins the one running. While a sync waits for the server, `save` can still run;
/// the pending marks then keep the new change safe for the next sync.
public actor OfflineFirstTodoRepository: TodoRepository {
    /// The most to-dos the server takes in one push (spec/openapi.yaml).
    public static let pushLimit = 500

    private let local: any TodoLocalDataSource
    private let remote: any TodoRemoteDataSource
    private var running: Task<Void, any Error>?

    public init(local: any TodoLocalDataSource, remote: any TodoRemoteDataSource) {
        self.local = local
        self.remote = remote
    }

    public nonisolated func observeTodos() -> AsyncStream<[Todo]> {
        local.observe()
    }

    public func todo(id: UUID) async throws -> Todo? {
        try await local.todo(id: id)
    }

    public func save(_ todo: Todo) async throws {
        try await local.save(todo)
    }

    public func sync() async throws {
        if let running {
            return try await running.value
        }
        let task = Task { try await self.pushThenPull() }
        running = task
        defer { running = nil }
        try await task.value
    }

    private func pushThenPull() async throws {
        // What one push cannot carry goes out in several. Each push clears its own marks, so a failure part way
        // loses nothing: the next sync sends only what is still pending.
        let pending = try await local.pending()
        for start in stride(from: 0, to: pending.count, by: Self.pushLimit) {
            let batch = Array(pending[start..<min(start + Self.pushLimit, pending.count)])
            do {
                _ = try await remote.push(batch)
            } catch {
                throw TodoError.syncFailed
            }
            try await local.clearPending(batch)
        }

        let changes: RemoteChanges
        do {
            changes = try await remote.changes(since: try await local.cursor())
        } catch {
            throw TodoError.syncFailed
        }
        try await local.apply(changes.todos, latestRevision: changes.latestRevision)
    }
}
