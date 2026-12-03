using TodoApp.Domain.Entities;
using TodoApp.Domain.Repositories;

namespace TodoApp.Domain.UseCases;

// The use cases of spec/README.md, one action each. The clock and new ids are passed in by the composition root, so
// the domain has no hidden inputs and the tests can fix them.

public sealed class ObserveTodos(ITodoRepository repository)
{
    public IAsyncEnumerable<IReadOnlyList<Todo>> Execute(CancellationToken cancellationToken) =>
        repository.ObserveTodos(cancellationToken);
}

public sealed class AddTodo(ITodoRepository repository, TimeProvider clock, Func<Guid> newId)
{
    public async Task<Todo> ExecuteAsync(string title)
    {
        var todo = new Todo(newId(), TodoTitle.Normalize(title), IsDone: false, clock.GetUtcNow(), Deleted: false);
        await repository.SaveAsync(todo);
        return todo;
    }
}

public sealed class RenameTodo(ITodoRepository repository, TimeProvider clock)
{
    public async Task ExecuteAsync(Guid id, string title)
    {
        var normalized = TodoTitle.Normalize(title);
        var todo = await Existing.GetAsync(repository, id);
        await repository.SaveAsync(todo with { Title = normalized, UpdatedAt = clock.GetUtcNow() });
    }
}

public sealed class SetTodoDone(ITodoRepository repository, TimeProvider clock)
{
    public async Task ExecuteAsync(Guid id, bool isDone)
    {
        var todo = await Existing.GetAsync(repository, id);
        await repository.SaveAsync(todo with { IsDone = isDone, UpdatedAt = clock.GetUtcNow() });
    }
}

public sealed class DeleteTodo(ITodoRepository repository, TimeProvider clock)
{
    public async Task ExecuteAsync(Guid id)
    {
        var todo = await Existing.GetAsync(repository, id);
        await repository.SaveAsync(todo with { Deleted = true, UpdatedAt = clock.GetUtcNow() });
    }
}

public sealed class SyncTodos(ITodoRepository repository)
{
    public Task ExecuteAsync() => repository.SyncAsync();
}

/// <summary>A to-do the user can still change: it exists and is not deleted.</summary>
file static class Existing
{
    public static async Task<Todo> GetAsync(ITodoRepository repository, Guid id) =>
        await repository.GetAsync(id) is { Deleted: false } todo ? todo : throw new TodoException(TodoError.NotFound);
}
