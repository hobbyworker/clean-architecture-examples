using TodoApp.Domain.Entities;

namespace TodoApp.Data.Remote;

/// <summary>What the server answers: to-dos and the latest revision on the server.</summary>
public sealed record RemoteChanges(IReadOnlyList<Todo> Todos, long LatestRevision);

/// <summary>The server API (spec/openapi.yaml) as the repository sees it. Every failure is
/// <see cref="TodoError.SyncFailed"/>.</summary>
public interface ITodoRemoteDataSource
{
    /// <summary>
    /// <c>POST /todos/changes</c>: sends changed to-dos, whole. The server receives them in this order.
    /// </summary>
    Task<RemoteChanges> PushAsync(IReadOnlyList<Todo> todos);

    /// <summary>
    /// <c>GET /todos/changes?since=</c>: the to-dos changed after the revision, deleted ones included.
    /// </summary>
    Task<RemoteChanges> ChangesAsync(long since);
}
