import Foundation
import Domain

/// The device database as the repository sees it: the to-dos, their pending marks, and the sync cursor.
public protocol TodoLocalDataSource: Sendable {
    /// The to-dos that are not deleted, most recently changed first, sent again after every write.
    func observe() -> AsyncStream<[Todo]>
    func todo(id: UUID) async throws -> Todo?
    /// Saves the to-do and marks it pending.
    func save(_ todo: Todo) async throws
    /// The to-dos marked pending, deleted ones included.
    func pending() async throws -> [Todo]
    /// Clears the pending mark of each sent to-do, unless it changed again while it was being sent.
    func clearPending(_ sent: [Todo]) async throws
    /// The latest revision this device has brought in from the server.
    func cursor() async throws -> Int
    /// Writes the to-dos from the server, except those pending on this device, then stores the new cursor.
    func apply(_ todos: [Todo], latestRevision: Int) async throws
}
