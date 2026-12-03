import Foundation
import Domain

/// Turns the three models of a to-do into one another: the database model (`TodoRecord`), the domain
/// `Todo`, and the API model (`TodoDTO`). Each stays in its own place; only this type knows all three.
enum TodoMapper {
    // MARK: Database model ↔ Todo

    static func todo(from record: TodoRecord) -> Todo {
        Todo(id: record.id, title: record.title, isDone: record.isDone, updatedAt: record.updatedAt, deleted: record.removed)
    }

    static func record(from todo: Todo, pending: Bool) -> TodoRecord {
        TodoRecord(id: todo.id, title: todo.title, isDone: todo.isDone, updatedAt: todo.updatedAt, removed: todo.deleted, pending: pending)
    }

    static func write(_ todo: Todo, to record: TodoRecord) {
        record.id = todo.id
        record.title = todo.title
        record.isDone = todo.isDone
        record.updatedAt = todo.updatedAt
        record.removed = todo.deleted
    }

    // MARK: Todo ↔ API model

    static func dto(from todo: Todo) -> TodoDTO {
        TodoDTO(
            id: todo.id.uuidString.lowercased(),  // the API uses lowercase UUIDs; `uuidString` is uppercase
            title: todo.title,
            isDone: todo.isDone,
            updatedAt: todo.updatedAt.formatted(timeFormat),
            deleted: todo.deleted,
            revision: nil
        )
    }

    static func todo(from dto: TodoDTO) throws -> Todo {
        guard let id = UUID(uuidString: dto.id), let updatedAt = try? timeFormat.parse(dto.updatedAt) else {
            throw TodoError.syncFailed
        }
        return Todo(id: id, title: dto.title, isDone: dto.isDone, updatedAt: updatedAt, deleted: dto.deleted)
    }

    /// UTC with milliseconds and a Z, the form the API uses: 2026-12-03T10:15:30.123Z.
    private static let timeFormat = Date.ISO8601FormatStyle(includingFractionalSeconds: true)
}
