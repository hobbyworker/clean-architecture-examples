"""The screen state against an in-memory repository: what the rows show, what a problem becomes, and that every change
is followed by a sync. It needs GObject, but no window and no display."""

import asyncio
from collections.abc import AsyncIterator, Callable
from contextlib import asynccontextmanager
from uuid import uuid4

import pytest

from fakes import FakeClock, FakeTodoRepository
from todo_app.domain import AddTodo, DeleteTodo, ObserveTodos, RenameTodo, SetTodoDone, SyncFailed, SyncTodos
from todo_app.presentation import TodoListViewModel, TodoProblem


@pytest.fixture
def repository() -> FakeTodoRepository:
    return FakeTodoRepository()


@pytest.fixture
def view_model(repository: FakeTodoRepository) -> TodoListViewModel:
    clock = FakeClock()
    return TodoListViewModel(
        ObserveTodos(repository),
        AddTodo(repository, clock, uuid4),
        RenameTodo(repository, clock),
        SetTodoDone(repository, clock),
        DeleteTodo(repository, clock),
        SyncTodos(repository),
        sync_interval=3600,
    )


@asynccontextmanager
async def running(view_model: TodoListViewModel) -> AsyncIterator[None]:
    """The view model as it is while its window is open."""
    run = asyncio.create_task(view_model.run())
    yield
    run.cancel()
    with pytest.raises(asyncio.CancelledError):
        await run


async def eventually(condition: Callable[[], bool]) -> None:
    """Waits until `condition` holds: the rows follow the repository asynchronously."""
    async with asyncio.timeout(2):
        while not condition():
            await asyncio.sleep(0.01)


def shown(view_model: TodoListViewModel) -> list[tuple[str, bool]]:
    return [(row.title, row.is_done) for row in view_model.rows]


async def test_adding_shows_the_row_clears_the_field_and_syncs(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    async with running(view_model):
        view_model.new_title = "  Buy milk "
        await view_model.add()
        await eventually(lambda: shown(view_model) == [("Buy milk", False)])
    assert view_model.new_title == ""
    assert view_model.problem is None
    assert repository.sync_count >= 1


async def test_a_blank_title_is_a_problem_and_keeps_the_field(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    problems = []
    view_model.connect("notify::problem", lambda *_: problems.append(view_model.problem))
    view_model.new_title = "   "
    await view_model.add()
    assert problems[-1] is TodoProblem.INVALID_TITLE
    assert view_model.new_title == "   "
    assert not repository.todos

    view_model.dismiss_problem()
    assert view_model.problem is None


async def test_a_failed_sync_keeps_the_change_and_shows_offline(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    repository.sync_error = SyncFailed()
    view_model.new_title = "Buy milk"
    await view_model.add()
    assert view_model.is_offline
    assert view_model.problem is None
    assert view_model.new_title == ""
    assert len(repository.todos) == 1

    repository.sync_error = None
    await view_model.sync()
    assert not view_model.is_offline
    assert not view_model.is_syncing


async def test_done_and_delete_follow_the_repository(view_model: TodoListViewModel):
    async with running(view_model):
        view_model.new_title = "Buy milk"
        await view_model.add()
        await eventually(lambda: shown(view_model) == [("Buy milk", False)])
        await view_model.toggle_done(view_model.rows[0])
        await eventually(lambda: shown(view_model) == [("Buy milk", True)])
        await view_model.delete(view_model.rows[0].id)
        await eventually(lambda: not shown(view_model))


async def test_a_list_that_did_not_change_leaves_the_rows_alone(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    async with running(view_model):
        view_model.new_title = "Buy milk"
        await view_model.add()
        await eventually(lambda: len(view_model.rows) == 1)
        row = view_model.rows[0]
        await repository.save(next(iter(repository.todos.values())))
        await asyncio.sleep(0.05)
        assert view_model.rows[0] is row


async def test_renaming_a_missing_todo_is_not_found(view_model: TodoListViewModel):
    await view_model.rename(uuid4(), "Anything")
    assert view_model.problem is TodoProblem.NOT_FOUND
