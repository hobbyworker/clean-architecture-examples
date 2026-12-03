using TodoApp.Data.Remote;
using TodoApp.Domain.Entities;

namespace TodoApp.Fakes;

/// <summary>
/// The server rules of spec/README.md, in memory: each accepted change gets the next revision and replaces the to-do
/// with the same id, so the change received last wins, and a push of more than 500 to-dos is refused. Tests can take
/// it offline, make the next pull fail, or do something while a push is on its way. Like the HTTP data source, it
/// fails with <see cref="TodoError.SyncFailed"/>.
/// </summary>
public sealed class FakeTodoServer : ITodoRemoteDataSource
{
    private readonly Lock gate = new();
    private readonly Dictionary<Guid, (Todo Todo, long Revision)> stored = [];
    private readonly List<int> pushSizes = [];
    private long latestRevision;
    private bool reachable = true;
    private bool failNextPull;
    private Func<Task>? duringNextPush;

    public void SetReachable(bool value)
    {
        lock (gate)
        {
            reachable = value;
        }
    }

    /// <summary>
    /// The next <see cref="ChangesAsync"/> fails once, as if the connection dropped halfway through a sync.
    /// </summary>
    public void FailNextPullOnce()
    {
        lock (gate)
        {
            failNextPull = true;
        }
    }

    /// <summary>
    /// Runs <paramref name="action"/> while the next push is on its way, before the server stores it.
    /// </summary>
    public void OnNextPush(Func<Task> action)
    {
        lock (gate)
        {
            duringNextPush = action;
        }
    }

    /// <summary>How many to-dos each accepted push carried, in order.</summary>
    public IReadOnlyList<int> PushSizes
    {
        get
        {
            lock (gate)
            {
                return [.. pushSizes];
            }
        }
    }

    /// <summary>How many to-dos the server keeps.</summary>
    public int Count
    {
        get
        {
            lock (gate)
            {
                return stored.Count;
            }
        }
    }

    public Todo? Stored(Guid id)
    {
        lock (gate)
        {
            return stored.TryGetValue(id, out var entry) ? entry.Todo : null;
        }
    }

    public async Task<RemoteChanges> PushAsync(IReadOnlyList<Todo> todos)
    {
        Func<Task>? action;
        lock (gate)
        {
            // The real server answers 400 to more than 500 to-dos.
            if (!reachable || todos.Count > 500)
            {
                throw new TodoException(TodoError.SyncFailed);
            }
            action = duringNextPush;
            duringNextPush = null;
        }
        if (action is not null)
        {
            await action();
        }
        lock (gate)
        {
            pushSizes.Add(todos.Count);
            foreach (var todo in todos)
            {
                latestRevision++;
                stored[todo.Id] = (todo, latestRevision);
            }
            return new RemoteChanges(todos, latestRevision);
        }
    }

    public Task<RemoteChanges> ChangesAsync(long since)
    {
        lock (gate)
        {
            if (!reachable || failNextPull)
            {
                failNextPull = false;
                return Task.FromException<RemoteChanges>(new TodoException(TodoError.SyncFailed));
            }
            var later = stored.Values.Where(entry => entry.Revision > since).OrderBy(entry => entry.Revision);
            return Task.FromResult(new RemoteChanges([.. later.Select(entry => entry.Todo)], latestRevision));
        }
    }
}
