using TodoApp.Domain.Entities;
using TodoApp.Domain.UseCases;
using TodoApp.Fakes;

namespace TodoApp.Domain.Tests;

/// <summary>The use cases against an in-memory repository. The clock and the new ids are fixed by the test.</summary>
public sealed class UseCaseTests
{
    private readonly FakeTodoRepository repository = new();
    private readonly TestClock clock = new(DateTimeOffset.UnixEpoch);

    [Fact]
    public async Task AddTodoSavesTheTrimmedTitleWithTheGivenIdAndTime()
    {
        var id = Guid.NewGuid();
        var add = new AddTodo(repository, clock, () => id);

        var todo = await add.ExecuteAsync("  Buy milk ");

        Assert.Equal(new Todo(id, "Buy milk", false, DateTimeOffset.FromUnixTimeSeconds(1), false), todo);
        Assert.Equal(todo, repository.Stored(id));
    }

    [Fact]
    public async Task AddTodoWithABlankTitleSavesNothing()
    {
        var add = new AddTodo(repository, clock, Guid.NewGuid);
        var error = await Assert.ThrowsAsync<TodoException>(() => add.ExecuteAsync("  "));
        Assert.Equal(TodoError.InvalidTitle, error.Error);
        Assert.Equal(0, repository.Count);
    }

    [Fact]
    public async Task EachChangeMovesUpdatedAtForward()
    {
        var todo = await new AddTodo(repository, clock, Guid.NewGuid).ExecuteAsync("Buy milk");

        await new RenameTodo(repository, clock).ExecuteAsync(todo.Id, "Buy oat milk");
        await new SetTodoDone(repository, clock).ExecuteAsync(todo.Id, true);
        await new DeleteTodo(repository, clock).ExecuteAsync(todo.Id);

        var stored = repository.Stored(todo.Id);
        Assert.NotNull(stored);
        Assert.Equal("Buy oat milk", stored.Title);
        Assert.True(stored.IsDone);
        Assert.True(stored.Deleted);
        Assert.Equal(DateTimeOffset.FromUnixTimeSeconds(4), stored.UpdatedAt);
    }

    [Fact]
    public async Task AMissingOrDeletedTodoIsNotFound()
    {
        var rename = new RenameTodo(repository, clock);
        var missing = await Assert.ThrowsAsync<TodoException>(() => rename.ExecuteAsync(Guid.NewGuid(), "Anything"));
        Assert.Equal(TodoError.NotFound, missing.Error);

        var todo = await new AddTodo(repository, clock, Guid.NewGuid).ExecuteAsync("Buy milk");
        await new DeleteTodo(repository, clock).ExecuteAsync(todo.Id);
        var deleted = await Assert.ThrowsAsync<TodoException>(() => rename.ExecuteAsync(todo.Id, "Anything"));
        Assert.Equal(TodoError.NotFound, deleted.Error);
    }

    [Fact]
    public async Task RenameChecksTheTitleFirst()
    {
        var todo = await new AddTodo(repository, clock, Guid.NewGuid).ExecuteAsync("Buy milk");
        var error = await Assert.ThrowsAsync<TodoException>(
            () => new RenameTodo(repository, clock).ExecuteAsync(todo.Id, "\n"));
        Assert.Equal(TodoError.InvalidTitle, error.Error);
        Assert.Equal("Buy milk", repository.Stored(todo.Id)?.Title);
    }
}
