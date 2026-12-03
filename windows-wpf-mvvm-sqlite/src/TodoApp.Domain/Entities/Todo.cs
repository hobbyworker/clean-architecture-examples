namespace TodoApp.Domain.Entities;

/// <summary>
/// A to-do (spec/README.md). A plain value: it knows nothing about the window, the database, or the server.
/// </summary>
/// <param name="UpdatedAt">
/// Set each time the user changes the to-do. Orders the list; conflicts are decided by the server instead.
/// </param>
/// <param name="Deleted">
/// Deleting marks the to-do instead of removing it, so the deletion can reach the other devices.
/// </param>
public sealed record Todo(Guid Id, string Title, bool IsDone, DateTimeOffset UpdatedAt, bool Deleted);
