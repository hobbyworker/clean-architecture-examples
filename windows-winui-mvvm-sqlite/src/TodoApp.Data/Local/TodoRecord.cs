namespace TodoApp.Data.Local;

/// <summary>
/// A row of the <c>todos</c> table: the database model of a to-do. It never leaves the data layer:
/// <see cref="TodoMapper"/> turns it into a domain <c>Todo</c>.
/// </summary>
/// <param name="Id">The id as lowercase text, as the API writes it.</param>
/// <param name="UpdatedAt">Milliseconds since 1970, UTC: SQLite has no date type, and the API's times have
/// milliseconds too.</param>
internal sealed record TodoRecord(string Id, string Title, bool IsDone, long UpdatedAt, bool Deleted);
