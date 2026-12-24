using TodoApp.Data.Local;
using TodoApp.Domain.Entities;
using TodoApp.Fakes;

namespace TodoApp.Data.Tests;

/// <summary>
/// The app scenarios of spec/scenarios.md (A1–A12). A <see cref="Device"/> is one copy of the app with its own
/// database; the devices of a test share one in-memory server and one clock.
/// </summary>
public sealed class SyncScenarioTests
{
    private readonly FakeTodoServer server = new();
    private readonly TestClock clock = new();

    [Fact]
    public async Task A1AddedTodoIsOnTopAtOnceAndPending()
    {
        using var device = new Device(server, clock);
        await device.AddAsync("First");
        var second = await device.AddAsync("Second");

        Assert.Equal(new[] { "Second", "First" }, Titles(await device.ListAsync()));
        Assert.Contains(second, await device.PendingAsync());
    }

    [Fact]
    public async Task A2BlankTitleSavesNothing()
    {
        using var device = new Device(server, clock);
        var error = await Assert.ThrowsAsync<TodoException>(() => device.AddAsync(" \n "));
        Assert.Equal(TodoError.InvalidTitle, error.Error);
        Assert.Empty(await device.ListAsync());
        Assert.Empty(await device.PendingAsync());
    }

    [Fact]
    public async Task A3RenameMarkDoneAndDeleteShowAtOnce()
    {
        using var device = new Device(server, clock);
        var milk = await device.AddAsync("Buy milk");
        var bread = await device.AddAsync("Buy bread");

        await device.RenameAsync(milk.Id, "Buy oat milk");
        await device.SetDoneAsync(milk.Id, true);
        await device.DeleteAsync(bread.Id);

        var list = await device.ListAsync();
        Assert.Equal(new[] { "Buy oat milk" }, Titles(list));
        Assert.True(list[0].IsDone);
    }

    [Fact]
    public async Task A4ChangesWaitForTheServer()
    {
        using var device = new Device(server, clock);
        server.SetReachable(false);
        var todo = await device.AddAsync("Buy milk");

        var error = await Assert.ThrowsAsync<TodoException>(device.SyncAsync);
        Assert.Equal(TodoError.SyncFailed, error.Error);
        Assert.Equal(new[] { todo }, await device.PendingAsync());

        server.SetReachable(true);
        await device.SyncAsync();
        Assert.Empty(await device.PendingAsync());
        Assert.Equal(todo, server.Stored(todo.Id));
    }

    [Fact]
    public async Task A5AnotherDeviceSeesTheTodoAfterSyncing()
    {
        using var phone = new Device(server, clock);
        using var tablet = new Device(server, clock);

        await phone.AddAsync("Buy milk");
        await phone.SyncAsync();
        await tablet.SyncAsync();

        Assert.Equal(new[] { "Buy milk" }, Titles(await tablet.ListAsync()));
    }

    [Fact]
    public async Task A6TheChangeTheServerReceivesLastWins()
    {
        using var phone = new Device(server, clock);
        using var tablet = new Device(server, clock);
        var todo = await phone.AddAsync("Buy milk");
        await phone.SyncAsync();
        await tablet.SyncAsync();

        server.SetReachable(false);
        await phone.RenameAsync(todo.Id, "From the phone");
        await tablet.RenameAsync(todo.Id, "From the tablet");
        server.SetReachable(true);
        await phone.SyncAsync();
        await tablet.SyncAsync();
        await phone.SyncAsync();

        Assert.Equal(new[] { "From the tablet" }, Titles(await phone.ListAsync()));
        Assert.Equal(new[] { "From the tablet" }, Titles(await tablet.ListAsync()));
    }

    [Fact]
    public async Task A7APullDoesNotOverwriteAPendingChange()
    {
        using var device = new Device(server, clock);
        var todo = await device.AddAsync("Buy milk");
        await device.SyncAsync();
        await device.RenameAsync(todo.Id, "Changed here");

        // The server sends an older version of the same to-do while the change here is still pending.
        await device.ApplyAsync([todo], 1);
        Assert.Equal(new[] { "Changed here" }, Titles(await device.ListAsync()));

        await device.SyncAsync();
        Assert.Equal("Changed here", server.Stored(todo.Id)?.Title);
    }

    [Fact]
    public async Task A8ASyncThatFailsWhilePullingLosesNothing()
    {
        using var device = new Device(server, clock);
        var todo = await device.AddAsync("Buy milk");
        await device.SyncAsync();
        var cursor = await device.CursorAsync();

        await device.RenameAsync(todo.Id, "Buy oat milk");
        server.FailNextPullOnce();
        await Assert.ThrowsAsync<TodoException>(device.SyncAsync);

        Assert.Equal(cursor, await device.CursorAsync());
        Assert.Equal("Buy oat milk", server.Stored(todo.Id)?.Title);
        await device.SyncAsync();
        Assert.True(await device.CursorAsync() > cursor);
    }

    [Fact]
    public async Task A9AChangeMadeWhileSendingStaysPending()
    {
        using var device = new Device(server, clock);
        var todo = await device.AddAsync("Buy milk");
        server.OnNextPush(() => device.RenameAsync(todo.Id, "Changed while sending"));

        await device.SyncAsync();
        Assert.Equal(new[] { "Changed while sending" }, Titles(await device.PendingAsync()));
        Assert.Equal(new[] { "Changed while sending" }, Titles(await device.ListAsync()));

        await device.SyncAsync();
        Assert.Equal("Changed while sending", server.Stored(todo.Id)?.Title);
        Assert.Empty(await device.PendingAsync());
    }

    [Fact]
    public async Task A9AChangeInTheSameMillisecondStaysPendingToo()
    {
        using var device = new Device(server, new TestClock { Step = TimeSpan.Zero });
        var todo = await device.AddAsync("Buy milk");

        server.OnNextPush(() => device.RenameAsync(todo.Id, "Changed while sending"));
        await device.SyncAsync();
        Assert.Equal(new[] { "Changed while sending" }, Titles(await device.PendingAsync()));

        server.OnNextPush(() => device.SetDoneAsync(todo.Id, true));
        await device.SyncAsync();
        Assert.True(Assert.Single(await device.PendingAsync()).IsDone);

        server.OnNextPush(() => device.DeleteAsync(todo.Id));
        await device.SyncAsync();
        Assert.True(Assert.Single(await device.PendingAsync()).Deleted);

        await device.SyncAsync();
        Assert.True(server.Stored(todo.Id)?.Deleted);
        Assert.Empty(await device.PendingAsync());
    }

    [Fact]
    public async Task ASyncCalledWhileOneRunsJoinsIt()
    {
        using var device = new Device(server, clock);
        await device.AddAsync("Buy milk");
        var pushing = new TaskCompletionSource(TaskCreationOptions.RunContinuationsAsynchronously);
        var release = new TaskCompletionSource(TaskCreationOptions.RunContinuationsAsynchronously);
        server.OnNextPush(async () =>
        {
            pushing.SetResult();
            await release.Task;
        });

        var first = device.SyncAsync();
        await pushing.Task.WaitAsync(TimeSpan.FromSeconds(10), TestContext.Current.CancellationToken);
        var second = device.SyncAsync();
        release.SetResult();
        await Task.WhenAll(first, second);

        Assert.Equal(new[] { 1 }, server.PushSizes);
        Assert.Empty(await device.PendingAsync());
    }

    [Fact]
    public async Task A10TheListAndPendingMarksSurviveARestart()
    {
        var folder = Directory.CreateTempSubdirectory("todo-tests-");
        try
        {
            var path = Path.Combine(folder.FullName, "Todo.db");
            Todo todo;
            using (var first = new Device(server, clock, EfCoreTodoLocalDataSource.Open(path)))
            {
                todo = await first.AddAsync("Buy milk");
            }
            using var reopened = new Device(server, clock, EfCoreTodoLocalDataSource.Open(path));

            Assert.Equal(new[] { todo }, await reopened.ListAsync());
            Assert.Equal(new[] { todo }, await reopened.PendingAsync());
        }
        finally
        {
            folder.Delete(recursive: true);
        }
    }

    [Fact]
    public async Task A11MoreThanOnePushCarriesGoesInSeveralPushes()
    {
        using var device = new Device(server, clock);
        for (var number = 1; number <= 501; number++)
        {
            await device.AddAsync($"To-do {number}");
        }

        await device.SyncAsync();

        Assert.Equal(new[] { 500, 1 }, server.PushSizes);
        Assert.Equal(501, server.Count);
        Assert.Empty(await device.PendingAsync());
    }

    [Fact]
    public async Task A12ADeletionReachesTheOtherDevice()
    {
        using var phone = new Device(server, clock);
        using var tablet = new Device(server, clock);
        var todo = await phone.AddAsync("Buy milk");
        await phone.SyncAsync();
        await tablet.SyncAsync();

        await phone.DeleteAsync(todo.Id);
        Assert.True(Assert.Single(await phone.PendingAsync(), pending => pending.Id == todo.Id).Deleted);
        await phone.SyncAsync();
        await tablet.SyncAsync();

        Assert.True(server.Stored(todo.Id)?.Deleted);
        Assert.Empty(await tablet.ListAsync());
    }

    private static string[] Titles(IEnumerable<Todo> todos) => [.. todos.Select(todo => todo.Title)];
}
