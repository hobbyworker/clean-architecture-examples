using TodoApp.Domain.Entities;

namespace TodoApp.Domain.Repositories;

/// <summary>
/// The port: what the use cases need from storage. The data layer implements it; the domain never knows how.
/// </summary>
public interface ITodoRepository
{
    /// <summary>
    /// The to-dos that are not deleted, most recently changed first, sent again whenever they change.
    /// </summary>
    IAsyncEnumerable<IReadOnlyList<Todo>> ObserveTodos(CancellationToken cancellationToken);

    /// <summary>The to-do with this id, deleted or not; null when there is none.</summary>
    Task<Todo?> GetAsync(Guid id);

    /// <summary>Saves the to-do on this device and marks it pending, so the next sync sends it.</summary>
    Task SaveAsync(Todo todo);

    /// <summary>Sends the pending changes, then brings in the changes other devices made.</summary>
    /// <exception cref="TodoException">
    /// <see cref="TodoError.SyncFailed"/> when the server could not be reached.
    /// </exception>
    Task SyncAsync();
}
