using TodoApp.Data.Local;
using TodoApp.Data.Remote;
using TodoApp.Domain.Entities;
using TodoApp.Domain.UseCases;
using TodoApp.Fakes;

namespace TodoApp.Data.Tests;

/// <summary>
/// One copy of the app: its own database and repository, and the use cases wired the way the app wires them. Every
/// step has a time limit, so a sync that never finishes fails its test instead of stopping the run.
/// </summary>
internal sealed class Device : IDisposable
{
    private static readonly TimeSpan TimeLimit = TimeSpan.FromSeconds(10);

    private readonly SqliteTodoLocalDataSource local;
    private readonly OfflineFirstTodoRepository repository;
    private readonly TestClock clock;

    public Device(ITodoRemoteDataSource remote, TestClock clock, SqliteTodoLocalDataSource? local = null)
    {
        this.local = local ?? SqliteTodoLocalDataSource.InMemory();
        repository = new OfflineFirstTodoRepository(this.local, remote);
        this.clock = clock;
    }

    public Task<Todo> AddAsync(string title) =>
        Limited(new AddTodo(repository, clock, Guid.NewGuid).ExecuteAsync(title));

    public Task RenameAsync(Guid id, string title) =>
        Limited(new RenameTodo(repository, clock).ExecuteAsync(id, title));

    public Task SetDoneAsync(Guid id, bool isDone) =>
        Limited(new SetTodoDone(repository, clock).ExecuteAsync(id, isDone));

    public Task DeleteAsync(Guid id) => Limited(new DeleteTodo(repository, clock).ExecuteAsync(id));

    public Task SyncAsync() => Limited(new SyncTodos(repository).ExecuteAsync());

    /// <summary>What the window would show now: the first list the repository sends.</summary>
    public Task<IReadOnlyList<Todo>> ListAsync() => Limited(FirstListAsync());

    // The local database itself, for what the window never sees: the pending marks and the cursor.

    public Task<IReadOnlyList<Todo>> PendingAsync() => Limited(local.PendingAsync());

    public Task<long> CursorAsync() => Limited(local.CursorAsync());

    public Task ApplyAsync(IReadOnlyList<Todo> todos, long latestRevision) =>
        Limited(local.ApplyAsync(todos, latestRevision));

    public void Dispose() => local.Dispose();

    private async Task<IReadOnlyList<Todo>> FirstListAsync()
    {
        await foreach (var list in new ObserveTodos(repository).Execute(TestContext.Current.CancellationToken))
        {
            return list;
        }
        return [];
    }

    private static Task Limited(Task task) => task.WaitAsync(TimeLimit, TestContext.Current.CancellationToken);

    private static Task<T> Limited<T>(Task<T> task) => task.WaitAsync(TimeLimit, TestContext.Current.CancellationToken);
}
