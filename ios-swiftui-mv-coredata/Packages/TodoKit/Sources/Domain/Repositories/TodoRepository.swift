import Foundation

/// The port: what the use cases need from storage. `DataLayer` implements it; the domain never knows how.
public protocol TodoRepository: Sendable {
    /// The to-dos that are not deleted, most recently changed first, sent again whenever they change.
    func observeTodos() -> AsyncStream<[Todo]>
    /// The to-do with this id, deleted or not; `nil` when there is none.
    func todo(id: UUID) async throws -> Todo?
    /// Saves the to-do on this device and marks it pending, so the next sync sends it.
    func save(_ todo: Todo) async throws
    /// Sends the pending changes, then brings in the changes other devices made. Throws `TodoError.syncFailed`.
    func sync() async throws
}
