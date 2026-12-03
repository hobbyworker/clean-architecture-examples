using TodoApp.Data.Remote;
using TodoApp.Fakes;

namespace TodoApp.Data.Tests;

/// <summary>
/// Two devices meeting on a real server from this repository, over HTTP. Runs only when TODO_SERVER_URL points at one
/// (for example <c>mise run serve</c> in server-python-fastapi); skipped otherwise.
/// </summary>
public sealed class LiveServerTests
{
    [Fact]
    public async Task TwoDevicesMeetOnARealServer()
    {
        var address = Environment.GetEnvironmentVariable("TODO_SERVER_URL");
        if (string.IsNullOrEmpty(address))
        {
            Assert.Skip("Set TODO_SERVER_URL to a running server");
            return;
        }
        using var http = new HttpClient { Timeout = TimeSpan.FromSeconds(10) };
        var remote = new HttpClientTodoRemoteDataSource(http, new Uri(address));
        var clock = new TestClock(DateTimeOffset.UtcNow);
        using var phone = new Device(remote, clock);
        using var tablet = new Device(remote, clock);

        var todo = await phone.AddAsync("Made on the phone");
        await phone.SyncAsync();
        await tablet.SyncAsync();
        Assert.Contains(await tablet.ListAsync(), listed => listed.Id == todo.Id);

        await tablet.RenameAsync(todo.Id, "Renamed on the tablet");
        await tablet.SyncAsync();
        await phone.SyncAsync();
        Assert.Equal("Renamed on the tablet", (await phone.ListAsync()).Single(listed => listed.Id == todo.Id).Title);

        await phone.DeleteAsync(todo.Id);
        await phone.SyncAsync();
        await tablet.SyncAsync();
        Assert.DoesNotContain(await tablet.ListAsync(), listed => listed.Id == todo.Id);
    }
}
