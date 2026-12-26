import asyncio
from collections.abc import Awaitable, Sequence
from dataclasses import dataclass
from enum import StrEnum
from uuid import UUID

from PySide6.QtCore import Property, QAbstractListModel, QByteArray, QModelIndex, QObject, Qt, Signal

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


@dataclass(frozen=True, slots=True)
class TodoRow:
    """One row of the list: only what the window shows. It never changes: a changed to-do is a new row."""

    id: UUID
    title: str
    is_done: bool


class TodoRows(QAbstractListModel):
    """The rows in the form a Qt list draws. A row's values go by these names in QML, where `id` means something
    else."""

    _ROLES = {
        Qt.ItemDataRole.UserRole: (QByteArray(b"todoId"), lambda row: str(row.id)),
        Qt.ItemDataRole.UserRole + 1: (QByteArray(b"title"), lambda row: row.title),
        Qt.ItemDataRole.UserRole + 2: (QByteArray(b"isDone"), lambda row: row.is_done),
    }

    def __init__(self) -> None:
        super().__init__()
        self._rows: list[TodoRow] = []

    def __iter__(self):
        return iter(self._rows)

    def show(self, rows: Sequence[TodoRow]) -> None:
        # A list that did not change leaves the window's rows (and its focus) alone.
        if rows != self._rows:
            self.beginResetModel()
            self._rows = list(rows)
            self.endResetModel()

    def rowCount(self, parent: QModelIndex | None = None) -> int:
        return len(self._rows)

    def data(self, index: QModelIndex, role: int = Qt.ItemDataRole.DisplayRole) -> object:
        if role not in self._ROLES or not index.isValid():
            return None
        _, value = self._ROLES[role]
        return value(self._rows[index.row()])

    def roleNames(self) -> dict[int, QByteArray]:
        return {role: name for role, (name, _) in self._ROLES.items()}


class TodoProblem(StrEnum):
    """What went wrong with something the user did, for the window to put into words."""

    INVALID_TITLE = "invalidTitle"
    NOT_FOUND = "notFound"
    FAILED = "failed"


def _observable(type: type, name: str, changed: Signal) -> Property:
    """A property the window can bind to: setting it to another value sends its `<name>Changed` signal."""

    def get(self: QObject) -> object:
        return getattr(self, f"_{name}")

    def set(self: QObject, value: object) -> None:
        if value != get(self):
            setattr(self, f"_{name}", value)
            getattr(self, f"{name}Changed").emit()

    return Property(type, get, set, notify=changed)


class TodoListViewModel(QObject):
    """The screen state of the to-do list (MVVM). It calls only use cases and turns their results into values the
    window draws. The window decides nothing; the words it shows for each problem live with the window.

    It is a QObject for its properties, which the window binds to; what the window reads is named as Qt names things.
    QtCore is all it uses of Qt, and nothing there draws. It lives on the window's thread. asyncio runs on Qt's event
    loop there, so every `await` comes back to that thread, and the properties change on it.
    """

    newTitleChanged = Signal()
    newTitle = _observable(str, "newTitle", newTitleChanged)

    problemChanged = Signal()
    problem = _observable(str, "problem", problemChanged)
    """A TodoProblem, or empty."""

    isOfflineChanged = Signal()
    isOffline = _observable(bool, "isOffline", isOfflineChanged)
    """The last sync could not reach the server. Changes stay on the device; the next sync sends them. This is a state
    to show quietly, not a problem to interrupt the user with."""

    isSyncingChanged = Signal()
    isSyncing = _observable(bool, "isSyncing", isSyncingChanged)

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
        self._newTitle, self._problem, self._isOffline, self._isSyncing = "", "", False, False
        self._rows = TodoRows()
        self._observe_todos = observe_todos
        self._add_todo = add_todo
        self._rename_todo = rename_todo
        self._set_todo_done = set_todo_done
        self._delete_todo = delete_todo
        self._sync_todos = sync_todos
        self._sync_interval = sync_interval

    @Property(QObject, constant=True)
    def rows(self) -> TodoRows:
        return self._rows

    async def run(self) -> None:
        """Keeps the rows up to date and syncs every interval until it is cancelled (the window does, as it closes)."""
        async with asyncio.TaskGroup() as tasks:
            tasks.create_task(self._keep_rows_up_to_date())
            tasks.create_task(self._sync_every_interval())

    async def add(self) -> None:
        if await self._change(self._add_todo(self.newTitle)):
            self.newTitle = ""
            await self.sync()

    async def rename(self, id: UUID, title: str) -> None:
        if await self._change(self._rename_todo(id, title)):
            await self.sync()

    async def toggle_done(self, id: UUID, is_done: bool) -> None:
        if await self._change(self._set_todo_done(id, not is_done)):
            await self.sync()

    async def delete(self, id: UUID) -> None:
        if await self._change(self._delete_todo(id)):
            await self.sync()

    async def sync(self) -> None:
        self.isSyncing = True
        try:
            await self._sync_todos()
            self.isOffline = False
        except TodoError:
            self.isOffline = True
        finally:
            self.isSyncing = False

    def dismiss_problem(self) -> None:
        self.problem = ""

    async def _keep_rows_up_to_date(self) -> None:
        async for todos in self._observe_todos():
            self._rows.show([TodoRow(todo.id, todo.title, todo.is_done) for todo in todos])

    async def _sync_every_interval(self) -> None:
        while True:
            await self.sync()
            await asyncio.sleep(self._sync_interval)

    async def _change(self, change: Awaitable[object]) -> bool:
        """Runs a change on the device. It is saved before any sync, so a failed sync never undoes it; the callers
        then sync to send it right away."""
        self.problem = ""
        try:
            await change
        except InvalidTitle:
            self.problem = TodoProblem.INVALID_TITLE
        except NotFound:
            self.problem = TodoProblem.NOT_FOUND
        except TodoError:
            self.problem = TodoProblem.FAILED
        return not self.problem
