using System.Globalization;
using System.Net;
using System.Net.Http.Json;
using System.Text.Json;
using TodoApp.Domain.Entities;

namespace TodoApp.Data.Remote;

/// <summary>
/// <see cref="ITodoRemoteDataSource"/> over HTTP with <see cref="HttpClient"/>. Every way the exchange can fail (no
/// connection, a timeout, an answer that is not 200, JSON that is not the API's) leaves as
/// <see cref="TodoError.SyncFailed"/>, so no HTTP or JSON exception crosses the layer.
/// </summary>
public sealed class HttpClientTodoRemoteDataSource(HttpClient http, Uri serverUrl) : ITodoRemoteDataSource
{
    // Relative to a base that ends in a slash, so a server under a path (http://host/api) keeps it.
    private readonly Uri changesUrl = new(
        serverUrl.AbsoluteUri.EndsWith('/') ? serverUrl : new Uri(serverUrl.AbsoluteUri + "/"), "todos/changes");

    public Task<RemoteChanges> PushAsync(IReadOnlyList<Todo> todos) =>
        SendAsync(new HttpRequestMessage(HttpMethod.Post, changesUrl)
        {
            Content = JsonContent.Create(
                new PushDto([.. todos.Select(TodoMapper.ToDto)]), TodoJsonContext.Default.PushDto),
        });

    public Task<RemoteChanges> ChangesAsync(long since) =>
        SendAsync(new HttpRequestMessage(HttpMethod.Get,
            new Uri(changesUrl.AbsoluteUri + "?since=" + since.ToString(CultureInfo.InvariantCulture))));

    private async Task<RemoteChanges> SendAsync(HttpRequestMessage request)
    {
        using (request)
        {
            try
            {
                using var response = await http.SendAsync(request).ConfigureAwait(false);
                if (response.StatusCode != HttpStatusCode.OK)
                {
                    throw new TodoException(TodoError.SyncFailed);
                }
                var body = await response.Content.ReadFromJsonAsync(TodoJsonContext.Default.ChangesDto)
                    .ConfigureAwait(false) ?? throw new TodoException(TodoError.SyncFailed);
                return new RemoteChanges([.. body.Changes.Select(TodoMapper.ToTodo)], body.LatestRevision);
            }
            catch (Exception e) when (e is HttpRequestException or TaskCanceledException or JsonException
                or NotSupportedException)
            {
                // No connection, no answer in time, or an answer that is not JSON of the API.
                throw new TodoException(TodoError.SyncFailed);
            }
        }
    }
}
