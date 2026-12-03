using System.Globalization;
using System.Net;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;
using TodoApp.Data.Remote;
using TodoApp.Domain.Entities;

namespace TodoApp.Data.Tests;

/// <summary>
/// The HTTP side: the JSON the app sends matches spec/openapi.yaml, and the requests go where they should.
/// <see cref="StubHandler"/> answers instead of a server, so these tests need no network.
/// </summary>
public sealed class RemoteApiTests
{
    private const string Answer = """
        {"changes":[{"id":"0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21","title":"Buy milk","isDone":false,
        "updatedAt":"2026-12-03T10:15:30.123Z","deleted":false,"revision":7}],"latestRevision":7}
        """;

    private readonly Todo todo = new(
        Guid.Parse("0B9C7E3A-2D4F-4B1C-9E8A-7F6D5C4B3A21"),
        "Buy milk",
        false,
        DateTimeOffset.Parse("2026-12-03T10:15:30.123Z", CultureInfo.InvariantCulture),
        false);

    [Fact]
    public void ATodoIsSentInTheApiForm()
    {
        var json = JsonSerializer.SerializeToNode(
            new PushDto([TodoMapper.ToDto(todo)]), TodoJsonContext.Default.PushDto);
        var change = Assert.IsType<JsonObject>(json?["changes"]?[0]);

        Assert.Equal("0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21", (string?)change["id"]);
        Assert.Equal("2026-12-03T10:15:30.123Z", (string?)change["updatedAt"]);
        Assert.False(change.ContainsKey("revision"));
        Assert.Equal(
            new[] { "deleted", "id", "isDone", "title", "updatedAt" },
            change.Select(field => field.Key).Order(StringComparer.Ordinal));
    }

    [Fact]
    public async Task PushPostsTheChangesAndReadsTheAnswer()
    {
        var stub = new StubHandler(HttpStatusCode.OK, Answer);
        using var http = new HttpClient(stub);
        var remote = new HttpClientTodoRemoteDataSource(http, new Uri("http://server.test"));

        var changes = await remote.PushAsync([todo]);

        Assert.Equal(HttpMethod.Post, stub.Sent?.Method);
        Assert.Equal("http://server.test/todos/changes", stub.Sent?.Url);
        Assert.Equal("application/json", stub.Sent?.ContentType);
        Assert.Equal(new[] { todo }, changes.Todos);
        Assert.Equal(7, changes.LatestRevision);
    }

    [Fact]
    public async Task ChangesAsksForTheChangesAfterTheCursor()
    {
        var stub = new StubHandler(HttpStatusCode.OK, """{"changes":[],"latestRevision":3}""");
        using var http = new HttpClient(stub);
        var remote = new HttpClientTodoRemoteDataSource(http, new Uri("http://server.test"));

        var changes = await remote.ChangesAsync(3);

        Assert.Equal(HttpMethod.Get, stub.Sent?.Method);
        Assert.Equal("http://server.test/todos/changes?since=3", stub.Sent?.Url);
        Assert.Empty(changes.Todos);
        Assert.Equal(3, changes.LatestRevision);
    }

    [Theory]
    [InlineData(HttpStatusCode.BadRequest, """{"error":{"code":"invalid_request","message":"bad"}}""")]
    [InlineData(HttpStatusCode.OK, "{\"changes\":[{\"id\":\"0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21\"}],"
        + "\"latestRevision\":1}")]
    [InlineData(HttpStatusCode.OK, "not JSON")]
    public async Task AnAnswerThatIsNotTheApisIsASyncFailure(HttpStatusCode status, string answer)
    {
        using var http = new HttpClient(new StubHandler(status, answer));
        var remote = new HttpClientTodoRemoteDataSource(http, new Uri("http://server.test"));

        var error = await Assert.ThrowsAsync<TodoException>(() => remote.ChangesAsync(0));
        Assert.Equal(TodoError.SyncFailed, error.Error);
    }
}

/// <summary>What a request carried, read while it was being sent.</summary>
internal sealed record SentRequest(HttpMethod Method, string? Url, string? ContentType, string? Body);

/// <summary>Answers every request with one answer, and remembers what was sent.</summary>
internal sealed class StubHandler(HttpStatusCode status, string answer) : HttpMessageHandler
{
    public SentRequest? Sent { get; private set; }

    protected override async Task<HttpResponseMessage> SendAsync(
        HttpRequestMessage request, CancellationToken cancellationToken)
    {
        var body = request.Content is null ? null : await request.Content.ReadAsStringAsync(cancellationToken);
        Sent = new SentRequest(
            request.Method, request.RequestUri?.AbsoluteUri, request.Content?.Headers.ContentType?.MediaType, body);
        return new HttpResponseMessage(status)
        {
            Content = new StringContent(answer, Encoding.UTF8, "application/json"),
        };
    }
}
