using System.Runtime.CompilerServices;
using System.Threading.Channels;
using Microsoft.Data.Sqlite;
using TodoApp.Domain.Entities;

namespace TodoApp.Data.Local;

/// <summary>
/// <see cref="ITodoLocalDataSource"/> on SQLite, in SQL.
/// </summary>
/// <remarks>
/// One connection does all the work, one operation at a time and off the caller's thread (SQLite answers
/// synchronously, so the window's thread would otherwise wait on the disk), and only <see cref="Todo"/> values leave:
/// rows never cross a layer. Writes and the lists sent to observers go through the same gate, so an observer never
/// receives an older list after a newer one.
/// </remarks>
public sealed class SqliteTodoLocalDataSource : ITodoLocalDataSource, IDisposable
{
    private readonly SqliteConnection connection;
    private readonly SemaphoreSlim gate = new(1, 1);
    private readonly Lock observersLock = new();
    private readonly List<Channel<IReadOnlyList<Todo>>> observers = [];

    private SqliteTodoLocalDataSource(string dataSource)
    {
        // Without pooling, closing the connection lets go of the file (or the memory) at once.
        var settings = new SqliteConnectionStringBuilder { DataSource = dataSource, Pooling = false };
        connection = new SqliteConnection(settings.ToString());
        connection.Open();
        // The database has one version, so its tables are made here rather than by migrations.
        using var create = Command("""
            CREATE TABLE IF NOT EXISTS todos (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                is_done INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted INTEGER NOT NULL,
                pending INTEGER NOT NULL);
            CREATE TABLE IF NOT EXISTS sync_state (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                cursor INTEGER NOT NULL);
            """);
        create.ExecuteNonQuery();
    }

    /// <summary>A database in a file, kept between launches. The composition root says where.</summary>
    public static SqliteTodoLocalDataSource Open(string path) => new(path);

    /// <summary>A database in memory, for tests. It lives as long as this object.</summary>
    public static SqliteTodoLocalDataSource InMemory() => new(":memory:");

    public async IAsyncEnumerable<IReadOnlyList<Todo>> Observe(
        [EnumeratorCancellation] CancellationToken cancellationToken)
    {
        var channel = Channel.CreateBounded<IReadOnlyList<Todo>>(
            new BoundedChannelOptions(1) { FullMode = BoundedChannelFullMode.DropOldest });
        // Registered and handed the current list inside the gate, so no write can fall between the two.
        await PerformAsync(() =>
        {
            var todos = VisibleTodos();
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

    public Task<Todo?> GetAsync(Guid id) => PerformAsync(() =>
    {
        using var command = Command("SELECT id, title, is_done, updated_at, deleted FROM todos WHERE id = $id");
        command.Parameters.AddWithValue("$id", id.ToString());
        return ReadTodos(command).SingleOrDefault();
    });

    public Task SaveAsync(Todo todo) => PerformAsync(() =>
    {
        using var command = TodoCommand("""
            INSERT INTO todos (id, title, is_done, updated_at, deleted, pending)
            VALUES ($id, $title, $isDone, $updatedAt, $deleted, 1)
            ON CONFLICT (id) DO UPDATE SET
                title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
                deleted = excluded.deleted, pending = 1
            """, todo);
        command.ExecuteNonQuery();
        Publish();
    });

    public Task<IReadOnlyList<Todo>> PendingAsync() => PerformAsync<IReadOnlyList<Todo>>(() =>
    {
        using var command = Command("SELECT id, title, is_done, updated_at, deleted FROM todos WHERE pending = 1");
        return ReadTodos(command);
    });

    public Task ClearPendingAsync(IReadOnlyList<Todo> sent) => PerformAsync(() =>
    {
        using var transaction = connection.BeginTransaction();
        foreach (var todo in sent)
        {
            // A to-do changed again while it was being sent no longer matches what was sent: it stays pending.
            using var command = TodoCommand("""
                UPDATE todos SET pending = 0
                WHERE id = $id AND title = $title AND is_done = $isDone AND updated_at = $updatedAt
                    AND deleted = $deleted
                """, todo, transaction);
            command.ExecuteNonQuery();
        }
        transaction.Commit();
    });

    public Task<long> CursorAsync() => PerformAsync(() =>
    {
        using var command = Command("SELECT cursor FROM sync_state WHERE id = 1");
        return command.ExecuteScalar() is long cursor ? cursor : 0;
    });

    public Task ApplyAsync(IReadOnlyList<Todo> todos, long latestRevision) => PerformAsync(() =>
    {
        // One transaction: the to-dos and the cursor are stored together or not at all.
        using var transaction = connection.BeginTransaction();
        foreach (var todo in todos)
        {
            // A change made on this device and not yet sent wins (the WHERE): it will reach the server after this one.
            using var command = TodoCommand("""
                INSERT INTO todos (id, title, is_done, updated_at, deleted, pending)
                VALUES ($id, $title, $isDone, $updatedAt, $deleted, 0)
                ON CONFLICT (id) DO UPDATE SET
                    title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
                    deleted = excluded.deleted
                WHERE todos.pending = 0
                """, todo, transaction);
            command.ExecuteNonQuery();
        }
        using var cursor = Command("""
            INSERT INTO sync_state (id, cursor) VALUES (1, $cursor)
            ON CONFLICT (id) DO UPDATE SET cursor = excluded.cursor
            """, transaction);
        cursor.Parameters.AddWithValue("$cursor", latestRevision);
        cursor.ExecuteNonQuery();
        transaction.Commit();
        Publish();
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

    private Task PerformAsync(Action work) => PerformAsync(() =>
    {
        work();
        return true;
    });

    /// <summary>
    /// The one way in, as Core Data's <c>perform</c> is on iOS: one operation at a time, on the thread pool, over the
    /// one connection.
    /// </summary>
    private async Task<T> PerformAsync<T>(Func<T> work)
    {
        await gate.WaitAsync().ConfigureAwait(false);
        try
        {
            return await Task.Run(work).ConfigureAwait(false);
        }
        finally
        {
            gate.Release();
        }
    }

    private SqliteCommand Command(string sql, SqliteTransaction? transaction = null)
    {
        var command = connection.CreateCommand();
        command.CommandText = sql;
        command.Transaction = transaction;
        return command;
    }

    /// <summary>A command with the to-do's fields, in the database's form, as its parameters.</summary>
    private SqliteCommand TodoCommand(string sql, Todo todo, SqliteTransaction? transaction = null)
    {
        var record = TodoMapper.ToRecord(todo);
        var command = Command(sql, transaction);
        command.Parameters.AddWithValue("$id", record.Id);
        command.Parameters.AddWithValue("$title", record.Title);
        command.Parameters.AddWithValue("$isDone", record.IsDone);
        command.Parameters.AddWithValue("$updatedAt", record.UpdatedAt);
        command.Parameters.AddWithValue("$deleted", record.Deleted);
        return command;
    }

    private static List<Todo> ReadTodos(SqliteCommand command)
    {
        using var reader = command.ExecuteReader();
        var todos = new List<Todo>();
        while (reader.Read())
        {
            var record = new TodoRecord(
                reader.GetString(0),
                reader.GetString(1),
                reader.GetBoolean(2),
                reader.GetInt64(3),
                reader.GetBoolean(4));
            todos.Add(TodoMapper.ToTodo(record));
        }
        return todos;
    }

    private List<Todo> VisibleTodos()
    {
        using var command = Command("""
            SELECT id, title, is_done, updated_at, deleted FROM todos
            WHERE deleted = 0
            ORDER BY updated_at DESC
            """);
        return ReadTodos(command);
    }

    /// <summary>Sends the list as it is now to every observer. Inside the gate only.</summary>
    private void Publish()
    {
        var todos = VisibleTodos();
        lock (observersLock)
        {
            foreach (var observer in observers)
            {
                observer.Writer.TryWrite(todos);
            }
        }
    }
}
