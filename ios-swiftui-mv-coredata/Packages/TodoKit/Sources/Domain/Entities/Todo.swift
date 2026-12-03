import Foundation

/// A to-do (spec/README.md). A plain value: it knows nothing about the screen, the database, or the server.
public struct Todo: Identifiable, Equatable, Sendable {
    public let id: UUID
    public var title: String
    public var isDone: Bool
    /// Set each time the user changes the to-do. Orders the list; conflicts are decided by the server instead.
    public var updatedAt: Date
    /// Deleting marks the to-do instead of removing it, so the deletion can reach the other devices.
    public var deleted: Bool

    public init(id: UUID, title: String, isDone: Bool, updatedAt: Date, deleted: Bool) {
        self.id = id
        self.title = title
        self.isDone = isDone
        self.updatedAt = updatedAt
        self.deleted = deleted
    }
}
