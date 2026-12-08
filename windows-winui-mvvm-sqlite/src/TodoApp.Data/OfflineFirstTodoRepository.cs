using TodoApp.Data.Local;
using TodoApp.Data.Remote;
using TodoApp.Domain.Entities;
using TodoApp.Domain.Repositories;

namespace TodoApp.Data;

/// <summary>
/// <see cref="ITodoRepository"/> with the device database as the source of truth.
/// </summary>
/// <remarks>
/// The window reads only the local database and never waits for the server. <see cref="SyncAsync"/> sends the pending
/// changes, at most <see cref="PushLimit"/> in one push, then brings in the changes other devices made (spec/README.md,
/// Sync). Only one sync runs at a time: a second call joins the one running. While a sync waits for the server,
/// <see cref="SaveAsync"/> can still run; the pending marks then keep the new change safe for the next sync.
/// </remarks>
public sealed class OfflineFirstTodoRepository(ITodoLocalDataSource local, ITodoRemoteDataSource remote)
    : ITodoRepository
{
    /// <summary>The most to-dos the server takes in one push: its limit (spec/openapi.yaml).</summary>
    public const int PushLimit = 500;

    private readonly Lock gate = new();
    private Task? running;

    public IAsyncEnumerable<IReadOnlyList<Todo>> ObserveTodos(CancellationToken cancellationToken) =>
        local.Observe(cancellationToken);

    public Task<Todo?> GetAsync(Guid id) => local.GetAsync(id);

    public Task SaveAsync(Todo todo) => local.SaveAsync(todo);

    public Task SyncAsync()
    {
        lock (gate)
        {
            if (running is not { IsCompleted: false })
            {
                // On the thread pool, so the caller (a window's thread) only waits for it.
                running = Task.Run(PushThenPullAsync);
            }
            return running;
        }
    }

    private async Task PushThenPullAsync()
    {
        // What one push cannot carry goes out in several. Each push clears its own marks, so a failure part way loses
        // nothing: the next sync sends only what is still pending.
        var pending = await local.PendingAsync();
        foreach (var batch in pending.Chunk(PushLimit))
        {
            await remote.PushAsync(batch);
            await local.ClearPendingAsync(batch);
        }
        // A failure here leaves the cursor where it was: the next sync asks again from there.
        var changes = await remote.ChangesAsync(await local.CursorAsync());
        await local.ApplyAsync(changes.Todos, changes.LatestRevision);
    }
}
