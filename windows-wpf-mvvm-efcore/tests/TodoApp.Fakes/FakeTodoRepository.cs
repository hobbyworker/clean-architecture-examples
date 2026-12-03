using System.Runtime.CompilerServices;
using System.Threading.Channels;
using TodoApp.Domain.Entities;
using TodoApp.Domain.Repositories;

namespace TodoApp.Fakes;

/// <summary>
/// <see cref="ITodoRepository"/> in memory, for testing the use cases and the screen state without a database or a
/// server.
/// </summary>
public sealed class FakeTodoRepository : ITodoRepository
{
    private readonly Lock gate = new();
    private readonly Dictionary<Guid, Todo> todos = [];
    private readonly List<Channel<IReadOnlyList<Todo>>> observers = [];
    private TodoException? syncError;
    private int syncCount;

    public FakeTodoRepository(params IEnumerable<Todo> todos)
    {
        foreach (var todo in todos)
        {
            this.todos[todo.Id] = todo;
        }
    }

    public int SyncCount
    {
        get
        {
            lock (gate)
            {
                return syncCount;
            }
        }
    }

    public int Count
    {
        get
        {
            lock (gate)
            {
                return todos.Count;
            }
        }
    }

    public Todo? Stored(Guid id)
    {
        lock (gate)
        {
            return todos.GetValueOrDefault(id);
        }
    }

    /// <summary>
    /// Every later <see cref="SyncAsync"/> fails with <paramref name="error"/>; null makes it succeed again.
    /// </summary>
    public void FailSync(TodoError? error)
    {
        lock (gate)
        {
            syncError = error is { } value ? new TodoException(value) : null;
        }
    }

    public async IAsyncEnumerable<IReadOnlyList<Todo>> ObserveTodos(
        [EnumeratorCancellation] CancellationToken cancellationToken)
    {
        var channel = Channel.CreateBounded<IReadOnlyList<Todo>>(
            new BoundedChannelOptions(1) { FullMode = BoundedChannelFullMode.DropOldest });
        lock (gate)
        {
            observers.Add(channel);
            channel.Writer.TryWrite(Visible());
        }
        try
        {
            await foreach (var list in channel.Reader.ReadAllAsync(cancellationToken))
            {
                yield return list;
            }
        }
        finally
        {
            lock (gate)
            {
                observers.Remove(channel);
            }
        }
    }

    public Task<Todo?> GetAsync(Guid id) => Task.FromResult(Stored(id));

    public Task SaveAsync(Todo todo)
    {
        lock (gate)
        {
            todos[todo.Id] = todo;
            var visible = Visible();
            foreach (var observer in observers)
            {
                observer.Writer.TryWrite(visible);
            }
        }
        return Task.CompletedTask;
    }

    public Task SyncAsync()
    {
        lock (gate)
        {
            syncCount++;
            return syncError is { } error ? Task.FromException(error) : Task.CompletedTask;
        }
    }

    private List<Todo> Visible() =>
        [.. todos.Values.Where(todo => !todo.Deleted).OrderByDescending(todo => todo.UpdatedAt)];
}
