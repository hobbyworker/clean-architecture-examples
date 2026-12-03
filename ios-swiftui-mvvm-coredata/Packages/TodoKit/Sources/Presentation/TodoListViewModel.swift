import Foundation
import Observation
import Domain

/// The screen state of the to-do list (MVVM). It calls only use cases and turns their results into values
/// the view draws. The view decides nothing; the words it shows for each problem live in the app's `Views`.
@MainActor
@Observable
public final class TodoListViewModel {
    /// One row of the list: only what the screen shows.
    public struct Row: Identifiable, Equatable, Sendable {
        public let id: UUID
        public let title: String
        public let isDone: Bool
    }

    /// What went wrong with something the user did, for the view to put into words.
    public enum Problem: Equatable, Sendable {
        case invalidTitle
        case notFound
        case failed
    }

    public private(set) var rows: [Row] = []
    public var newTitle = ""
    public private(set) var problem: Problem?
    /// The last sync could not reach the server. Changes stay on the device; the next sync sends them.
    /// This is a state to show quietly, not a problem to interrupt the user with.
    public private(set) var isOffline = false
    public private(set) var isSyncing = false

    private let observeTodos: ObserveTodos
    private let addTodo: AddTodo
    private let renameTodo: RenameTodo
    private let setTodoDone: SetTodoDone
    private let deleteTodo: DeleteTodo
    private let syncTodos: SyncTodos
    private let syncInterval: Duration

    public init(
        observeTodos: ObserveTodos,
        addTodo: AddTodo,
        renameTodo: RenameTodo,
        setTodoDone: SetTodoDone,
        deleteTodo: DeleteTodo,
        syncTodos: SyncTodos,
        syncInterval: Duration = .seconds(60)
    ) {
        self.observeTodos = observeTodos
        self.addTodo = addTodo
        self.renameTodo = renameTodo
        self.setTodoDone = setTodoDone
        self.deleteTodo = deleteTodo
        self.syncTodos = syncTodos
        self.syncInterval = syncInterval
    }

    /// Keeps the rows up to date and syncs every `syncInterval` until the calling task is cancelled
    /// (SwiftUI cancels `.task` when the view goes away).
    public func run() async {
        async let observing: Void = keepRowsUpToDate()
        async let syncing: Void = syncEveryInterval()
        _ = await (observing, syncing)
    }

    private func keepRowsUpToDate() async {
        for await todos in observeTodos() {
            rows = todos.map { Row(id: $0.id, title: $0.title, isDone: $0.isDone) }
        }
    }

    private func syncEveryInterval() async {
        while !Task.isCancelled {
            await sync()
            try? await Task.sleep(for: syncInterval)
        }
    }

    public func add() async {
        guard await change({ try await self.addTodo(title: self.newTitle) }) else { return }
        newTitle = ""
        await sync()
    }

    public func rename(_ id: UUID, to title: String) async {
        guard await change({ try await self.renameTodo(id: id, title: title) }) else { return }
        await sync()
    }

    public func toggleDone(_ row: Row) async {
        guard await change({ try await self.setTodoDone(id: row.id, isDone: !row.isDone) }) else { return }
        await sync()
    }

    public func delete(_ id: UUID) async {
        guard await change({ try await self.deleteTodo(id: id) }) else { return }
        await sync()
    }

    public func sync() async {
        isSyncing = true
        defer { isSyncing = false }
        do {
            try await syncTodos()
            isOffline = false
        } catch {
            isOffline = true
        }
    }

    public func dismissProblem() {
        problem = nil
    }

    /// Runs a change on the device. It is saved before any sync, so a failed sync never undoes it;
    /// the callers then sync to send it right away.
    private func change(_ action: () async throws -> Void) async -> Bool {
        problem = nil
        do {
            try await action()
            return true
        } catch {
            problem = Self.problem(for: error)
            return false
        }
    }

    private static func problem(for error: any Error) -> Problem {
        switch error as? TodoError {
        case .invalidTitle: .invalidTitle
        case .notFound: .notFound
        case .syncFailed, nil: .failed
        }
    }
}
