import Foundation
import Domain

/// What the server answers: to-dos and the latest revision on the server.
public struct RemoteChanges: Equatable, Sendable {
    public var todos: [Todo]
    public var latestRevision: Int

    public init(todos: [Todo], latestRevision: Int) {
        self.todos = todos
        self.latestRevision = latestRevision
    }
}

/// The server API (spec/openapi.yaml) as the repository sees it.
public protocol TodoRemoteDataSource: Sendable {
    /// `POST /todos/changes`: send changed to-dos, whole. The server received them in this order.
    func push(_ todos: [Todo]) async throws -> RemoteChanges
    /// `GET /todos/changes?since=`: the to-dos changed after `revision`, deleted ones included.
    func changes(since revision: Int) async throws -> RemoteChanges
}
