import Foundation
import Observation
import Domain

/// The to-do list as the app's views see it (MV). It holds the list, the sync state and the actions, and calls
/// only use cases. It goes into the environment once; each view reads it there and keeps its own state (what is
/// being typed, which alert is showing) in `@State`.
@MainActor
@Observable
public final class TodoListModel {
    /// One to-do: only what the views show.
    public struct Item: Identifiable, Equatable, Sendable {
        public let id: UUID
        public let title: String
        public let isDone: Bool
    }

    /// Why an action failed, for the view that started it to put into words.
    public enum Failure: Error, Equatable, Sendable {
        case invalidTitle
        case notFound
        case failed
    }

    public private(set) var items: [Item] = []
    /// The last sync could not reach the server. Changes stay on the device; the next sync sends them.
    /// This is a state to show quietly, not a failure to interrupt the user with.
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

    /// Keeps the items up to date and syncs every `syncInterval` until the calling task is cancelled
    /// (SwiftUI cancels `.task` when the view goes away).
    public func run() async {
        async let observing: Void = keepItemsUpToDate()
        async let syncing: Void = syncEveryInterval()
        _ = await (observing, syncing)
    }

    private func keepItemsUpToDate() async {
        for await todos in observeTodos() {
            items = todos.map { Item(id: $0.id, title: $0.title, isDone: $0.isDone) }
        }
    }

    private func syncEveryInterval() async {
        while !Task.isCancelled {
            await sync()
            try? await Task.sleep(for: syncInterval)
        }
    }

    public func add(title: String) async throws(Failure) {
        try await change { try await self.addTodo(title: title) }
    }

    public func rename(_ id: UUID, to title: String) async throws(Failure) {
        try await change { try await self.renameTodo(id: id, title: title) }
    }

    public func toggleDone(_ item: Item) async throws(Failure) {
        try await change { try await self.setTodoDone(id: item.id, isDone: !item.isDone) }
    }

    public func delete(_ id: UUID) async throws(Failure) {
        try await change { try await self.deleteTodo(id: id) }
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

    /// Runs a change on the device and returns as soon as it is saved, so the view can go on (clear the field)
    /// without waiting for the server. The sync that sends the change runs on its own; if it fails, the change
    /// stays on the device and the model shows offline.
    private func change(_ action: () async throws -> Void) async throws(Failure) {
        do {
            try await action()
        } catch {
            throw Self.failure(for: error)
        }
        Task { await sync() }
    }

    private static func failure(for error: any Error) -> Failure {
        switch error as? TodoError {
        case .invalidTitle: .invalidTitle
        case .notFound: .notFound
        case .syncFailed, nil: .failed
        }
    }
}
