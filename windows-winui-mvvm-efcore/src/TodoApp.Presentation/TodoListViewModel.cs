using System.Diagnostics;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using TodoApp.Domain.Entities;
using TodoApp.Domain.UseCases;

namespace TodoApp.Presentation;

/// <summary>One row of the list: only what the window shows.</summary>
public sealed record TodoRow(Guid Id, string Title, bool IsDone);

/// <summary>What went wrong with something the user did, for the window to put into words.</summary>
public enum TodoProblem
{
    InvalidTitle,
    NotFound,
    Failed,
}

/// <summary>
/// The screen state of the to-do list (MVVM). It calls only use cases and turns their results into values the window
/// draws. The window decides nothing; the words it shows for each problem live with the window.
/// </summary>
/// <remarks>
/// It lives on the window's thread: the window makes it and calls it there, and it awaits without
/// <c>ConfigureAwait(false)</c>, so every await (each list of <c>await foreach</c> too) comes back through that
/// thread's synchronization context. Its properties change on the window's thread, and no dispatcher appears here.
/// </remarks>
public sealed partial class TodoListViewModel : ObservableObject
{
    private readonly ObserveTodos observeTodos;
    private readonly AddTodo addTodo;
    private readonly RenameTodo renameTodo;
    private readonly SetTodoDone setTodoDone;
    private readonly DeleteTodo deleteTodo;
    private readonly SyncTodos syncTodos;
    private readonly TimeProvider clock;
    private readonly TimeSpan syncInterval;

    /// <param name="clock">
    /// Times the syncs every <paramref name="syncInterval"/>, 60 seconds unless a test says otherwise.
    /// </param>
    public TodoListViewModel(
        ObserveTodos observeTodos,
        AddTodo addTodo,
        RenameTodo renameTodo,
        SetTodoDone setTodoDone,
        DeleteTodo deleteTodo,
        SyncTodos syncTodos,
        TimeProvider clock,
        TimeSpan? syncInterval = null)
    {
        this.observeTodos = observeTodos;
        this.addTodo = addTodo;
        this.renameTodo = renameTodo;
        this.setTodoDone = setTodoDone;
        this.deleteTodo = deleteTodo;
        this.syncTodos = syncTodos;
        this.clock = clock;
        this.syncInterval = syncInterval ?? TimeSpan.FromSeconds(60);
        Rows = [];
        NewTitle = "";
    }

    [ObservableProperty]
    public partial IReadOnlyList<TodoRow> Rows { get; private set; }

    [ObservableProperty]
    public partial string NewTitle { get; set; }

    [ObservableProperty]
    public partial TodoProblem? Problem { get; private set; }

    /// <summary>
    /// The last sync could not reach the server. Changes stay on the device; the next sync sends them. This is a
    /// state to show quietly, not a problem to interrupt the user with.
    /// </summary>
    [ObservableProperty]
    public partial bool IsOffline { get; private set; }

    [ObservableProperty]
    public partial bool IsSyncing { get; private set; }

    /// <summary>
    /// Keeps the rows up to date and syncs every interval until <paramref name="cancellationToken"/> is cancelled
    /// (the window cancels it when it closes).
    /// </summary>
    public async Task RunAsync(CancellationToken cancellationToken)
    {
        try
        {
            await Task.WhenAll(KeepRowsUpToDateAsync(cancellationToken), SyncEveryIntervalAsync(cancellationToken));
        }
        catch (OperationCanceledException) when (cancellationToken.IsCancellationRequested)
        {
            // The window has closed.
        }
    }

    [RelayCommand(AllowConcurrentExecutions = true)]
    public async Task AddAsync()
    {
        if (!await ChangeAsync(() => addTodo.ExecuteAsync(NewTitle)))
        {
            return;
        }
        NewTitle = "";
        await SyncAsync();
    }

    public async Task RenameAsync(Guid id, string title)
    {
        if (await ChangeAsync(() => renameTodo.ExecuteAsync(id, title)))
        {
            await SyncAsync();
        }
    }

    [RelayCommand(AllowConcurrentExecutions = true)]
    public async Task ToggleDoneAsync(TodoRow row)
    {
        if (await ChangeAsync(() => setTodoDone.ExecuteAsync(row.Id, !row.IsDone)))
        {
            await SyncAsync();
        }
    }

    [RelayCommand(AllowConcurrentExecutions = true)]
    public async Task DeleteAsync(Guid id)
    {
        if (await ChangeAsync(() => deleteTodo.ExecuteAsync(id)))
        {
            await SyncAsync();
        }
    }

    [RelayCommand(AllowConcurrentExecutions = true)]
    public async Task SyncAsync()
    {
        IsSyncing = true;
        try
        {
            await syncTodos.ExecuteAsync();
            IsOffline = false;
        }
        catch (TodoException)
        {
            IsOffline = true;
        }
        finally
        {
            IsSyncing = false;
        }
    }

    public void DismissProblem() => Problem = null;

    private async Task KeepRowsUpToDateAsync(CancellationToken cancellationToken)
    {
        await foreach (var todos in observeTodos.Execute(cancellationToken))
        {
            var rows = todos.Select(todo => new TodoRow(todo.Id, todo.Title, todo.IsDone)).ToList();
            // Rows compare by value: a list that did not change leaves the window's rows (and its focus) alone.
            if (!rows.SequenceEqual(Rows))
            {
                Rows = rows;
            }
        }
    }

    private async Task SyncEveryIntervalAsync(CancellationToken cancellationToken)
    {
        while (!cancellationToken.IsCancellationRequested)
        {
            await SyncAsync();
            await Task.Delay(syncInterval, clock, cancellationToken);
        }
    }

    /// <summary>
    /// Runs a change on the device. It is saved before any sync, so a failed sync never undoes it; the callers then
    /// sync to send it right away.
    /// </summary>
    private async Task<bool> ChangeAsync(Func<Task> change)
    {
        Problem = null;
        try
        {
            await change();
            return true;
        }
        catch (TodoException e)
        {
            Problem = e.Error switch
            {
                TodoError.InvalidTitle => TodoProblem.InvalidTitle,
                TodoError.NotFound => TodoProblem.NotFound,
                TodoError.SyncFailed => TodoProblem.Failed,
                _ => throw new UnreachableException(),
            };
            return false;
        }
    }
}
