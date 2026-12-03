import Foundation
import SwiftData

/// The database model of a to-do. It never leaves DataLayer: `TodoMapper` turns it into a domain `Todo`.
///
/// The spec's `deleted` is stored as `removed`. On macOS 26, SwiftData gave back `false` for a property named
/// `deleted` once it was saved as `true` (the name of `NSManagedObject.isDeleted`), so a deletion never left the
/// device. `TodoMapper` translates.
@Model
final class TodoRecord {
    @Attribute(.unique) var id: UUID
    var title: String
    var isDone: Bool
    var updatedAt: Date
    var removed: Bool
    /// Changed on this device and not yet accepted by the server.
    var pending: Bool

    init(id: UUID, title: String, isDone: Bool, updatedAt: Date, removed: Bool, pending: Bool) {
        self.id = id
        self.title = title
        self.isDone = isDone
        self.updatedAt = updatedAt
        self.removed = removed
        self.pending = pending
    }
}

/// One row: the latest revision this device has brought in from the server.
@Model
final class SyncState {
    var cursor: Int

    init(cursor: Int) {
        self.cursor = cursor
    }
}

/// The models of the store, in one place for the containers that open it.
enum TodoStoreModel {
    static let schema = Schema([TodoRecord.self, SyncState.self])
}
