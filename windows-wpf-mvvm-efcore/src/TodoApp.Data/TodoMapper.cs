using System.Globalization;
using TodoApp.Data.Local;
using TodoApp.Data.Remote;
using TodoApp.Domain.Entities;

namespace TodoApp.Data;

/// <summary>
/// Turns the three models of a to-do into one another: the database model (<see cref="TodoRecord"/>), the domain
/// <see cref="Todo"/>, and the API model (<see cref="TodoDto"/>). Each stays in its own place; only this type knows
/// all three.
/// </summary>
internal static class TodoMapper
{
    /// <summary>UTC with milliseconds and a Z, the form the API uses: 2026-12-03T10:15:30.123Z.</summary>
    private const string TimeFormat = "yyyy-MM-dd'T'HH:mm:ss.fff'Z'";

    // Database model ↔ Todo

    public static Todo ToTodo(TodoRecord record) => new(
        record.Id,
        record.Title,
        record.IsDone,
        DateTimeOffset.FromUnixTimeMilliseconds(record.UpdatedAt),
        record.Deleted);

    public static void Write(Todo todo, TodoRecord record)
    {
        record.Id = todo.Id;
        record.Title = todo.Title;
        record.IsDone = todo.IsDone;
        record.UpdatedAt = todo.UpdatedAt.ToUnixTimeMilliseconds();
        record.Deleted = todo.Deleted;
    }

    // Todo ↔ API model

    public static TodoDto ToDto(Todo todo) => new(
        todo.Id.ToString(), // lowercase, as the API wants it
        todo.Title,
        todo.IsDone,
        todo.UpdatedAt.UtcDateTime.ToString(TimeFormat, CultureInfo.InvariantCulture),
        todo.Deleted);

    /// <exception cref="TodoException"><see cref="TodoError.SyncFailed"/> when the server sent something that is not
    /// a to-do of the API.</exception>
    public static Todo ToTodo(TodoDto dto)
    {
        if (!Guid.TryParse(dto.Id, out var id)
            || !DateTimeOffset.TryParseExact(dto.UpdatedAt, TimeFormat, CultureInfo.InvariantCulture,
                DateTimeStyles.AssumeUniversal, out var updatedAt))
        {
            throw new TodoException(TodoError.SyncFailed);
        }
        return new Todo(id, dto.Title, dto.IsDone, updatedAt, dto.Deleted);
    }
}
