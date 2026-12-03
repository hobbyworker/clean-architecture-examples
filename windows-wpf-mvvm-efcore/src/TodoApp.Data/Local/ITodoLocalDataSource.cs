using TodoApp.Domain.Entities;

namespace TodoApp.Data.Local;

/// <summary>
/// The device database as the repository sees it: the to-dos, their pending marks, and the sync cursor.
/// </summary>
public interface ITodoLocalDataSource
{
    /// <summary>The to-dos that are not deleted, most recently changed first, sent again after every write.</summary>
    IAsyncEnumerable<IReadOnlyList<Todo>> Observe(CancellationToken cancellationToken);

    Task<Todo?> GetAsync(Guid id);

    /// <summary>Saves the to-do and marks it pending.</summary>
    Task SaveAsync(Todo todo);

    /// <summary>The to-dos marked pending, deleted ones included.</summary>
    Task<IReadOnlyList<Todo>> PendingAsync();

    /// <summary>Clears the pending mark of each sent to-do, unless it changed again while it was being sent.</summary>
    Task ClearPendingAsync(IReadOnlyList<Todo> sent);

    /// <summary>The latest revision this device has brought in from the server.</summary>
    Task<long> CursorAsync();

    /// <summary>
    /// Writes the to-dos from the server, except those pending on this device, then stores the new cursor.
    /// </summary>
    Task ApplyAsync(IReadOnlyList<Todo> todos, long latestRevision);
}
