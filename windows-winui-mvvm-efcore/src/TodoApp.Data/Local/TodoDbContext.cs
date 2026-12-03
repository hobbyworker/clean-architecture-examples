using Microsoft.EntityFrameworkCore;

namespace TodoApp.Data.Local;

/// <summary>The database model of a to-do. It never leaves the data layer: <see cref="TodoMapper"/> turns it into a
/// domain <c>Todo</c>.</summary>
internal sealed class TodoRecord
{
    public Guid Id { get; set; }

    public string Title { get; set; } = "";

    public bool IsDone { get; set; }

    /// <summary>Milliseconds since 1970, UTC: SQLite has no date type, and EF Core cannot order by a
    /// <c>DateTimeOffset</c> there. The API's times have milliseconds too.</summary>
    public long UpdatedAt { get; set; }

    public bool Deleted { get; set; }

    /// <summary>Changed on this device and not yet accepted by the server.</summary>
    public bool Pending { get; set; }
}

/// <summary>One row: the latest revision this device has brought in from the server.</summary>
internal sealed class SyncStateRecord
{
    public const int TheOnly = 1;

    public int Id { get; set; } = TheOnly;

    public long Cursor { get; set; }
}

/// <summary>The EF Core model of the device database. Like the records, it stays in the data layer.</summary>
internal sealed class TodoDbContext(DbContextOptions<TodoDbContext> options) : DbContext(options)
{
    public DbSet<TodoRecord> Todos => Set<TodoRecord>();

    public DbSet<SyncStateRecord> SyncState => Set<SyncStateRecord>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        // The ids come from the domain (a new to-do's from the device that made it), never from the database.
        modelBuilder.Entity<TodoRecord>().Property(record => record.Id).ValueGeneratedNever();
        modelBuilder.Entity<SyncStateRecord>().Property(state => state.Id).ValueGeneratedNever();
    }
}
