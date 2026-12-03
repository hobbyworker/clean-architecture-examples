import Foundation
import Domain
import DataLayer

/// The server rules of spec/README.md, in memory: each accepted change gets the next revision and replaces
/// the to-do with the same id, so the change received last wins, and a push of more than 500 to-dos is refused.
/// Tests can take it offline, make the next pull fail, or do something while a push is on its way.
public actor FakeTodoServer: TodoRemoteDataSource {
    private var stored: [UUID: (todo: Todo, revision: Int)] = [:]
    private var latestRevision = 0
    private var reachable = true
    private var failNextPull = false
    private var duringNextPush: (@Sendable () async -> Void)?
    /// How many to-dos each accepted push carried, in order.
    public private(set) var pushSizes: [Int] = []

    public init() {}

    public func setReachable(_ value: Bool) {
        reachable = value
    }

    /// The next `changes(since:)` fails once, as if the connection dropped halfway through a sync.
    public func failNextPullOnce() {
        failNextPull = true
    }

    /// Runs `action` while the next push is on its way, before the server stores it.
    public func onNextPush(_ action: @escaping @Sendable () async -> Void) {
        duringNextPush = action
    }

    public func todo(id: UUID) -> Todo? {
        stored[id]?.todo
    }

    public var count: Int {
        stored.count
    }

    public func push(_ todos: [Todo]) async throws -> RemoteChanges {
        guard reachable else { throw URLError(.notConnectedToInternet) }
        // The real server answers 400 to more than 500 to-dos.
        guard todos.count <= 500 else { throw URLError(.badServerResponse) }
        if let action = duringNextPush {
            duringNextPush = nil
            await action()
        }
        pushSizes.append(todos.count)
        for todo in todos {
            latestRevision += 1
            stored[todo.id] = (todo, latestRevision)
        }
        return RemoteChanges(todos: todos, latestRevision: latestRevision)
    }

    public func changes(since revision: Int) async throws -> RemoteChanges {
        guard reachable else { throw URLError(.notConnectedToInternet) }
        if failNextPull {
            failNextPull = false
            throw URLError(.networkConnectionLost)
        }
        let later = stored.values.filter { $0.revision > revision }.sorted { $0.revision < $1.revision }
        return RemoteChanges(todos: later.map(\.todo), latestRevision: latestRevision)
    }
}
