import CoreData

/// The database model of a to-do. It never leaves DataLayer: `TodoMapper` turns it into a domain `Todo`.
///
/// `NSManagedObject` already has a `deleted` property (`isDeleted`), so the attribute for the spec's
/// `deleted` field is called `removed` here. The database and the domain do not have to use the same names.
@objc(TodoRecord)
final class TodoRecord: NSManagedObject {
    @NSManaged var id: UUID
    @NSManaged var title: String
    @NSManaged var isDone: Bool
    @NSManaged var updatedAt: Date
    @NSManaged var removed: Bool
    /// Changed on this device and not yet accepted by the server.
    @NSManaged var pending: Bool
}

/// One row: the latest revision this device has brought in from the server.
@objc(SyncState)
final class SyncState: NSManagedObject {
    @NSManaged var cursor: Int64
}

/// The Core Data model, written in code so the package builds with `swift build` as well as Xcode.
enum TodoStoreModel {
    /// One model for the whole process: Core Data wants a single entity description per managed object class.
    /// It is never changed after it is made, so sharing it between threads is safe.
    nonisolated(unsafe) static let shared: NSManagedObjectModel = make()

    private static func make() -> NSManagedObjectModel {
        let todo = NSEntityDescription()
        todo.name = "TodoRecord"
        todo.managedObjectClassName = "TodoRecord"
        todo.properties = [
            attribute("id", .UUIDAttributeType),
            attribute("title", .stringAttributeType),
            attribute("isDone", .booleanAttributeType),
            attribute("updatedAt", .dateAttributeType),
            attribute("removed", .booleanAttributeType),
            attribute("pending", .booleanAttributeType),
        ]
        todo.uniquenessConstraints = [["id"]]

        let state = NSEntityDescription()
        state.name = "SyncState"
        state.managedObjectClassName = "SyncState"
        state.properties = [attribute("cursor", .integer64AttributeType, defaultValue: 0)]

        let model = NSManagedObjectModel()
        model.entities = [todo, state]
        return model
    }

    private static func attribute(_ name: String, _ type: NSAttributeType, defaultValue: Any? = nil) -> NSAttributeDescription {
        let attribute = NSAttributeDescription()
        attribute.name = name
        attribute.attributeType = type
        attribute.isOptional = false
        attribute.defaultValue = defaultValue
        return attribute
    }
}
