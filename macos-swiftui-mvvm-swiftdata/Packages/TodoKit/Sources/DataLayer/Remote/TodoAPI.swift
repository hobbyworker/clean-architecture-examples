/// The API models of spec/openapi.yaml, field for field. Only `TodoMapper` turns them into domain values.

struct TodoDTO: Codable, Equatable, Sendable {
    var id: String
    var title: String
    var isDone: Bool
    var updatedAt: String
    var deleted: Bool
    /// Given by the server. `nil` when an app sends the to-do, and then it is left out of the JSON.
    var revision: Int?
}

struct PushDTO: Encodable, Sendable {
    var changes: [TodoDTO]
}

struct ChangesDTO: Decodable, Sendable {
    var changes: [TodoDTO]
    var latestRevision: Int
}
