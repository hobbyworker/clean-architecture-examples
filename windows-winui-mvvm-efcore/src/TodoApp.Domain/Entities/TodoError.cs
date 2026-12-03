namespace TodoApp.Domain.Entities;

/// <summary>Every error the use cases report.</summary>
public enum TodoError
{
    /// <summary>The title is empty after trimming, or longer than 200 code points. Nothing is saved.</summary>
    InvalidTitle,

    /// <summary>There is no to-do with that id.</summary>
    NotFound,

    /// <summary>The server could not be reached or refused the request. Local changes stay pending.</summary>
    SyncFailed,
}

/// <summary>
/// How a <see cref="TodoError"/> travels: the one exception the use cases throw. The data layer turns the server's
/// failures into it before they leave the layer, so the inner layers catch this type and nothing else.
/// </summary>
public sealed class TodoException(TodoError error) : Exception($"To-do error: {error}")
{
    public TodoError Error { get; } = error;
}
