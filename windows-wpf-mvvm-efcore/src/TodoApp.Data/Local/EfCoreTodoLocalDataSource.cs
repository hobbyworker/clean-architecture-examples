using System.Runtime.CompilerServices;
using System.Threading.Channels;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using TodoApp.Domain.Entities;

namespace TodoApp.Data.Local;

/// <summary>
/// <see cref="ITodoLocalDataSource"/> on EF Core and SQLite.
/// </summary>
/// <remarks>
/// One connection does all the work, one operation at a time and off the caller's thread (SQLite answers
/// synchronously, so the window's thread would otherwise wait on the disk), and only <see cref="Todo"/> values leave:
/// records never cross a layer. Writes and the lists sent to observers go through the same gate, so an observer never
/// receives an older list after a newer one.
/// </remarks>
public sealed class EfCoreTodoLocalDataSource : ITodoLocalDataSource, IDisposable
{
    private readonly SqliteConnection connection;
    private readonly DbContextOptions<TodoDbContext> options;
    private readonly SemaphoreSlim gate = new(1, 1);
    private readonly Lock observersLock = new();
    private readonly List<Channel<IReadOnlyList<Todo>>> observers = [];

    private EfCoreTodoLocalDataSource(string dataSource)
    {
        // Without pooling, closing the connection lets go of the file (or the memory) at once.
        var settings = new SqliteConnectionStringBuilder { DataSource = dataSource, Pooling = false };
        connection = new SqliteConnection(settings.ToString());
        connection.Open();
        options = new DbContextOptionsBuilder<TodoDbContext>().UseSqlite(connection).Options;
        using var db = new TodoDbContext(options);
        // The sample's database has one version, so it is made from the model rather than by migrations.
        db.Database.EnsureCreated();
    }

    /// <summary>A database in a file, kept between launches. The composition root says where.</summary>
    public static EfCoreTodoLocalDataSource Open(string path) => new(path);

    /// <summary>A database in memory, for tests. It lives as long as this object.</summary>
    public static EfCoreTodoLocalDataSource InMemory() => new(":memory:");

    public async IAsyncEnumerable<IReadOnlyList<Todo>> Observe(
        [EnumeratorCancellation] CancellationToken cancellationToken)
    {
        var channel = Channel.CreateBounded<IReadOnlyList<Todo>>(
            new BoundedChannelOptions(1) { FullMode = BoundedChannelFullMode.DropOldest });
        // Registered and handed the current list inside the gate, so no write can fall between the two.
        await PerformAsync(async db =>
        {
            var todos = await VisibleTodosAsync(db).ConfigureAwait(false);
            lock (observersLock)
            {
                observers.Add(channel);
            }
            channel.Writer.TryWrite(todos);
        }).ConfigureAwait(false);
        try
        {
            await foreach (var todos in channel.Reader.ReadAllAsync(cancellationToken).ConfigureAwait(false))
            {
                yield return todos;
            }
        }
        finally
        {
            lock (observersLock)
            {
                observers.Remove(channel);
            }
        }
    }

    public Task<Todo?> GetAsync(Guid id) => PerformAsync<Todo?>(async db =>
        await db.Todos.AsNoTracking().SingleOrDefaultAsync(record => record.Id == id).ConfigureAwait(false)
            is { } record ? TodoMapper.ToTodo(record) : null);

    public Task SaveAsync(Todo todo) => PerformAsync(async db =>
    {
        var record = await db.Todos.FindAsync(todo.Id).ConfigureAwait(false)
            ?? db.Todos.Add(new TodoRecord { Id = todo.Id }).Entity;
        TodoMapper.Write(todo, record);
        record.Pending = true;
        await db.SaveChangesAsync().ConfigureAwait(false);
        await PublishAsync(db).ConfigureAwait(false);
    });

    public Task<IReadOnlyList<Todo>> PendingAsync() => PerformAsync<IReadOnlyList<Todo>>(async db =>
        (await db.Todos.AsNoTracking().Where(record => record.Pending).ToListAsync().ConfigureAwait(false))
            .ConvertAll(TodoMapper.ToTodo));

    public Task ClearPendingAsync(IReadOnlyList<Todo> sent) => PerformAsync(async db =>
    {
        foreach (var todo in sent)
        {
            // A to-do changed again while it was being sent no longer matches what was sent: it stays pending.
            var record = await db.Todos.FindAsync(todo.Id).ConfigureAwait(false);
            if (record is not null && TodoMapper.ToTodo(record) == todo)
            {
                record.Pending = false;
            }
        }
        await db.SaveChangesAsync().ConfigureAwait(false);
    });

    public Task<long> CursorAsync() => PerformAsync(async db =>
        (await db.SyncState.AsNoTracking().SingleOrDefaultAsync().ConfigureAwait(false))?.Cursor ?? 0);

    public Task ApplyAsync(IReadOnlyList<Todo> todos, long latestRevision) => PerformAsync(async db =>
    {
        foreach (var todo in todos)
        {
            var record = await db.Todos.FindAsync(todo.Id).ConfigureAwait(false);
            // A change made on this device and not yet sent wins: it will reach the server after this one.
            if (record is { Pending: true })
            {
                continue;
            }
            TodoMapper.Write(todo, record ?? db.Todos.Add(new TodoRecord { Id = todo.Id }).Entity);
        }
        var state = await db.SyncState.FindAsync(SyncStateRecord.TheOnly).ConfigureAwait(false)
            ?? db.SyncState.Add(new SyncStateRecord()).Entity;
        state.Cursor = latestRevision;
        // One SaveChanges is one transaction: the to-dos and the cursor are stored together or not at all.
        await db.SaveChangesAsync().ConfigureAwait(false);
        await PublishAsync(db).ConfigureAwait(false);
    });

    /// <summary>Closes the database. The app keeps it open for as long as it runs; the tests close theirs.</summary>
    public void Dispose()
    {
        lock (observersLock)
        {
            foreach (var observer in observers)
            {
                observer.Writer.TryComplete();
            }
        }
        connection.Dispose();
        gate.Dispose();
    }

    private Task PerformAsync(Func<TodoDbContext, Task> work) => PerformAsync(async db =>
    {
        await work(db).ConfigureAwait(false);
        return true;
    });

    /// <summary>
    /// The one way in, as Core Data's <c>perform</c> is on iOS: one operation at a time, on the thread pool, with a
    /// context of its own over the one connection.
    /// </summary>
    private async Task<T> PerformAsync<T>(Func<TodoDbContext, Task<T>> work)
    {
        await gate.WaitAsync().ConfigureAwait(false);
        try
        {
            return await Task.Run(async () =>
            {
                await using var db = new TodoDbContext(options);
                return await work(db).ConfigureAwait(false);
            }).ConfigureAwait(false);
        }
        finally
        {
            gate.Release();
        }
    }

    /// <summary>Sends the list as it is now to every observer. Inside the gate only.</summary>
    private async Task PublishAsync(TodoDbContext db)
    {
        var todos = await VisibleTodosAsync(db).ConfigureAwait(false);
        lock (observersLock)
        {
            foreach (var observer in observers)
            {
                observer.Writer.TryWrite(todos);
            }
        }
    }

    private static async Task<IReadOnlyList<Todo>> VisibleTodosAsync(TodoDbContext db) =>
        (await db.Todos.AsNoTracking()
            .Where(record => !record.Deleted)
            .OrderByDescending(record => record.UpdatedAt)
            .ToListAsync().ConfigureAwait(false))
        .ConvertAll(TodoMapper.ToTodo);
}
