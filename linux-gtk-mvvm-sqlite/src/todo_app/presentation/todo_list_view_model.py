import asyncio
from collections.abc import Awaitable
from enum import Enum, auto
from uuid import UUID

from gi.repository import Gio, GObject

from todo_app.domain import (
    AddTodo,
    DeleteTodo,
    InvalidTitle,
    NotFound,
    ObserveTodos,
    RenameTodo,
    SetTodoDone,
    SyncTodos,
    TodoError,
)


class TodoRow(GObject.Object):
    """One row of the list: only what the window shows. It never changes: a changed to-do is a new row."""

    def __init__(self, id: UUID, title: str, is_done: bool) -> None:
        super().__init__()
        self.id = id
        self.title = title
        self.is_done = is_done

    def shows_the_same_as(self, other: TodoRow) -> bool:
        return (self.id, self.title, self.is_done) == (other.id, other.title, other.is_done)


class TodoProblem(Enum):
    """What went wrong with something the user did, for the window to put into words."""

    INVALID_TITLE = auto()
    NOT_FOUND = auto()
    FAILED = auto()


class TodoListViewModel(GObject.Object):
    """The screen state of the to-do list (MVVM). It calls only use cases and turns their results into values the
    window draws. The window decides nothing; the words it shows for each problem live with the window.

    It is a GObject for its properties: GObject is GLib's object system, and the window binds its widgets to them.
    Nothing here is GTK. It lives on the window's thread. asyncio runs on GLib's main loop there, so every `await`
    comes back to that thread, and the properties change on it.
    """

    new_title = GObject.Property(type=str, default="")

    problem = GObject.Property(type=object)
    """A TodoProblem, or None."""

    is_offline = GObject.Property(type=bool, default=False)
    """The last sync could not reach the server. Changes stay on the device; the next sync sends them. This is a state
    to show quietly, not a problem to interrupt the user with."""

    is_syncing = GObject.Property(type=bool, default=False)

    def __init__(
        self,
        observe_todos: ObserveTodos,
        add_todo: AddTodo,
        rename_todo: RenameTodo,
        set_todo_done: SetTodoDone,
        delete_todo: DeleteTodo,
        sync_todos: SyncTodos,
        sync_interval: float = 60,
    ) -> None:
        super().__init__()
        self._observe_todos = observe_todos
        self._add_todo = add_todo
        self._rename_todo = rename_todo
        self._set_todo_done = set_todo_done
        self._delete_todo = delete_todo
        self._sync_todos = sync_todos
        self._sync_interval = sync_interval
        self.rows = Gio.ListStore(item_type=TodoRow)

    async def run(self) -> None:
        """Keeps the rows up to date and syncs every interval until it is cancelled (the window does, as it closes)."""
        async with asyncio.TaskGroup() as tasks:
            tasks.create_task(self._keep_rows_up_to_date())
            tasks.create_task(self._sync_every_interval())

    async def add(self) -> None:
        if await self._change(self._add_todo(self.new_title)):
            self.new_title = ""
            await self.sync()

    async def rename(self, id: UUID, title: str) -> None:
        if await self._change(self._rename_todo(id, title)):
            await self.sync()

    async def toggle_done(self, row: TodoRow) -> None:
        if await self._change(self._set_todo_done(row.id, not row.is_done)):
            await self.sync()

    async def delete(self, id: UUID) -> None:
        if await self._change(self._delete_todo(id)):
            await self.sync()

    async def sync(self) -> None:
        self.is_syncing = True
        try:
            await self._sync_todos()
            self.is_offline = False
        except TodoError:
            self.is_offline = True
        finally:
            self.is_syncing = False

    def dismiss_problem(self) -> None:
        self.problem = None

    async def _keep_rows_up_to_date(self) -> None:
        async for todos in self._observe_todos():
            rows = [TodoRow(todo.id, todo.title, todo.is_done) for todo in todos]
            # A list that did not change leaves the window's rows (and its focus) alone.
            if len(rows) != len(self.rows) or not all(map(TodoRow.shows_the_same_as, rows, self.rows)):
                self.rows.splice(0, len(self.rows), rows)

    async def _sync_every_interval(self) -> None:
        while True:
            await self.sync()
            await asyncio.sleep(self._sync_interval)

    async def _change(self, change: Awaitable[object]) -> bool:
        """Runs a change on the device. It is saved before any sync, so a failed sync never undoes it; the callers
        then sync to send it right away."""
        self.problem = None
        try:
            await change
        except InvalidTitle:
            self.problem = TodoProblem.INVALID_TITLE
        except NotFound:
            self.problem = TodoProblem.NOT_FOUND
        except TodoError:
            self.problem = TodoProblem.FAILED
        return self.problem is None
