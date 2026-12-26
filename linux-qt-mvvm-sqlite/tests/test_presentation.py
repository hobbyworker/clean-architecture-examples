"""The screen state against an in-memory repository: what the rows show, what a problem becomes, and that every change
is followed by a sync. It needs QtCore, but no window and no display."""

import asyncio
from collections.abc import AsyncIterator, Callable
from contextlib import asynccontextmanager
from uuid import uuid4

import pytest

from fakes import FakeClock, FakeTodoRepository
from todo_app.domain import AddTodo, DeleteTodo, ObserveTodos, RenameTodo, SetTodoDone, SyncFailed, SyncTodos
from todo_app.presentation import TodoListViewModel, TodoProblem, TodoRow, TodoRows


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
        view_model.newTitle = "  Buy milk "
        await view_model.add()
        await eventually(lambda: shown(view_model) == [("Buy milk", False)])
    assert view_model.newTitle == ""
    assert view_model.problem == ""
    assert repository.sync_count >= 1


async def test_a_blank_title_is_a_problem_and_keeps_the_field(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    problems = []
    view_model.problemChanged.connect(lambda: problems.append(view_model.problem))
    view_model.newTitle = "   "
    await view_model.add()
    assert problems == [TodoProblem.INVALID_TITLE]
    assert view_model.newTitle == "   "
    assert not repository.todos

    view_model.dismiss_problem()
    assert view_model.problem == ""


async def test_a_failed_sync_keeps_the_change_and_shows_offline(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    repository.sync_error = SyncFailed()
    view_model.newTitle = "Buy milk"
    await view_model.add()
    assert view_model.isOffline
    assert view_model.problem == ""
    assert view_model.newTitle == ""
    assert len(repository.todos) == 1

    repository.sync_error = None
    await view_model.sync()
    assert not view_model.isOffline
    assert not view_model.isSyncing


async def test_done_and_delete_follow_the_repository(view_model: TodoListViewModel):
    async with running(view_model):
        view_model.newTitle = "Buy milk"
        await view_model.add()
        await eventually(lambda: shown(view_model) == [("Buy milk", False)])
        [row] = view_model.rows
        await view_model.toggle_done(row.id, row.is_done)
        await eventually(lambda: shown(view_model) == [("Buy milk", True)])
        await view_model.delete(row.id)
        await eventually(lambda: not shown(view_model))


async def test_a_list_that_did_not_change_leaves_the_rows_alone(
    view_model: TodoListViewModel, repository: FakeTodoRepository
):
    async with running(view_model):
        view_model.newTitle = "Buy milk"
        await view_model.add()
        await eventually(lambda: shown(view_model) == [("Buy milk", False)])
        redrawn = []
        view_model.rows.modelReset.connect(lambda: redrawn.append(True))
        await repository.save(next(iter(repository.todos.values())))
        await asyncio.sleep(0.05)
        assert not redrawn


def test_the_window_reads_the_rows_by_name():
    rows, row = TodoRows(), TodoRow(uuid4(), "Buy milk", True)
    rows.show([row])
    values = {bytes(name): rows.data(rows.index(0, 0), role) for role, name in rows.roleNames().items()}
    assert rows.rowCount() == 1
    assert values == {b"todoId": str(row.id), b"title": "Buy milk", b"isDone": True}


async def test_renaming_a_missing_todo_is_not_found(view_model: TodoListViewModel):
    await view_model.rename(uuid4(), "Anything")
    assert view_model.problem == TodoProblem.NOT_FOUND
