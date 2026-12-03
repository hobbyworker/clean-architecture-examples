using TodoApp.Domain.Entities;
using TodoApp.Domain.UseCases;
using TodoApp.Fakes;

namespace TodoApp.Presentation.Tests;

/// <summary>
/// The screen state against an in-memory repository: what the rows show, what a problem becomes, and that every
/// change is followed by a sync.
/// </summary>
public sealed class TodoListViewModelTests
{
    private readonly FakeTodoRepository repository = new();
    private readonly TestClock clock = new();

    [Fact(Timeout = 10_000)]
    public async Task AddingShowsTheRowClearsTheFieldAndSyncs()
    {
        var viewModel = MakeViewModel();
        using var running = CancellationTokenSource.CreateLinkedTokenSource(TestContext.Current.CancellationToken);
        var run = viewModel.RunAsync(running.Token);

        viewModel.NewTitle = "  Buy milk ";
        await viewModel.AddAsync();

        Assert.True(await Eventually(() => viewModel.Rows is [{ Title: "Buy milk" }]));
        Assert.Empty(viewModel.NewTitle);
        Assert.Null(viewModel.Problem);
        Assert.True(repository.SyncCount >= 1);
        await running.CancelAsync();
        await run;
    }

    [Fact]
    public async Task ABlankTitleIsAProblemAndKeepsTheField()
    {
        var viewModel = MakeViewModel();
        viewModel.NewTitle = "   ";
        await viewModel.AddAsync();

        Assert.Equal(TodoProblem.InvalidTitle, viewModel.Problem);
        Assert.Equal("   ", viewModel.NewTitle);
        Assert.Equal(0, repository.Count);
    }

    [Fact]
    public async Task AFailedSyncKeepsTheChangeAndShowsOffline()
    {
        var viewModel = MakeViewModel();
        repository.FailSync(TodoError.SyncFailed);
        viewModel.NewTitle = "Buy milk";
        await viewModel.AddAsync();

        Assert.True(viewModel.IsOffline);
        Assert.Null(viewModel.Problem);
        Assert.Empty(viewModel.NewTitle);
        Assert.Equal(1, repository.Count);

        repository.FailSync(null);
        await viewModel.SyncAsync();
        Assert.False(viewModel.IsOffline);
    }

    [Fact(Timeout = 10_000)]
    public async Task DoneAndDeleteFollowTheRepository()
    {
        var todo = new Todo(Guid.NewGuid(), "Buy milk", false, clock.GetUtcNow(), false);
        await repository.SaveAsync(todo);
        var viewModel = MakeViewModel();
        using var running = CancellationTokenSource.CreateLinkedTokenSource(TestContext.Current.CancellationToken);
        var run = viewModel.RunAsync(running.Token);

        Assert.True(await Eventually(() => viewModel.Rows.Count == 1));
        await viewModel.ToggleDoneAsync(viewModel.Rows[0]);
        Assert.True(await Eventually(() => viewModel.Rows is [{ IsDone: true }]));

        await viewModel.DeleteAsync(todo.Id);
        Assert.True(await Eventually(() => viewModel.Rows.Count == 0));
        await running.CancelAsync();
        await run;
    }

    [Fact]
    public async Task RenamingAMissingTodoIsNotFound()
    {
        var viewModel = MakeViewModel();
        await viewModel.RenameAsync(Guid.NewGuid(), "Anything");
        Assert.Equal(TodoProblem.NotFound, viewModel.Problem);
    }

    private TodoListViewModel MakeViewModel() => new(
        new ObserveTodos(repository),
        new AddTodo(repository, clock, Guid.NewGuid),
        new RenameTodo(repository, clock),
        new SetTodoDone(repository, clock),
        new DeleteTodo(repository, clock),
        new SyncTodos(repository),
        clock,
        syncInterval: TimeSpan.FromHours(1));

    /// <summary>
    /// Waits until <paramref name="condition"/> holds, for up to two seconds: the rows follow the repository
    /// asynchronously.
    /// </summary>
    private static async Task<bool> Eventually(Func<bool> condition)
    {
        for (var tries = 0; tries < 200 && !condition(); tries++)
        {
            await Task.Delay(10, TestContext.Current.CancellationToken);
        }
        return condition();
    }
}
