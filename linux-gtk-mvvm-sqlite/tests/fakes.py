"""What the tests share: a clock they set, and a repository and a server in memory."""

import asyncio
from collections.abc import AsyncIterator, Awaitable, Callable, Sequence
from datetime import UTC, datetime, timedelta
from uuid import UUID

from todo_app.data import RemoteChanges
from todo_app.domain import SyncFailed, Todo, TodoError


class FakeClock:
    """A clock that moves one second forward on every reading, so every change is later than the one before.

    With a `step` of zero it stands still, as a clock does for two changes within the same millisecond.
    """

    def __init__(self, start: datetime = datetime(2027, 1, 15, 8, tzinfo=UTC), step: timedelta = timedelta(seconds=1)):
        self._time = start
        self._step = step

    def __call__(self) -> datetime:
        self._time += self._step
        return self._time


class FakeTodoRepository:
    """`TodoRepository` in memory, for testing the use cases and the screen state without a database or a server."""

    def __init__(self) -> None:
        self.todos: dict[UUID, Todo] = {}
        self.sync_count = 0
        self.sync_error: TodoError | None = None
        """Every sync fails with this error; None makes it succeed again."""
        self._observers: list[asyncio.Queue[list[Todo]]] = []

    async def observe(self) -> AsyncIterator[list[Todo]]:
        lists: asyncio.Queue[list[Todo]] = asyncio.Queue()
        self._observers.append(lists)
        lists.put_nowait(self._visible())
        while True:
            yield await lists.get()

    async def get(self, id: UUID) -> Todo | None:
        return self.todos.get(id)

    async def save(self, todo: Todo) -> None:
        self.todos[todo.id] = todo
        for lists in self._observers:
            lists.put_nowait(self._visible())

    async def sync(self) -> None:
        self.sync_count += 1
        if self.sync_error:
            raise self.sync_error

    def _visible(self) -> list[Todo]:
        visible = [todo for todo in self.todos.values() if not todo.deleted]
        return sorted(visible, key=lambda todo: todo.updated_at, reverse=True)


class FakeTodoServer:
    """The server rules of spec/README.md, in memory: each accepted change gets the next revision and replaces the
    to-do with the same id, so the change received last wins, and a push of more than 500 to-dos is refused.

    Tests can take it offline, make the next pull fail, or do something while a push is on its way. Like the HTTP data
    source, it fails with SyncFailed.
    """

    def __init__(self) -> None:
        self.reachable = True
        self.fail_next_pull = False
        """The next `changes` fails once, as if the connection dropped halfway through a sync."""
        self.during_next_push: Callable[[], Awaitable[object]] | None = None
        """Runs while the next push is on its way, before the server stores it."""
        self.push_sizes: list[int] = []
        """How many to-dos each accepted push carried, in order."""
        self.stored: dict[UUID, Todo] = {}
        self._revisions: dict[UUID, int] = {}
        self._latest_revision = 0

    async def push(self, todos: Sequence[Todo]) -> RemoteChanges:
        # The real server answers 400 to more than 500 to-dos.
        if not self.reachable or len(todos) > 500:
            raise SyncFailed
        action, self.during_next_push = self.during_next_push, None
        if action:
            await action()
        self.push_sizes.append(len(todos))
        for todo in todos:
            self._latest_revision += 1
            self.stored[todo.id] = todo
            self._revisions[todo.id] = self._latest_revision
        return RemoteChanges(list(todos), self._latest_revision)

    async def changes(self, since: int) -> RemoteChanges:
        if not self.reachable or self.fail_next_pull:
            self.fail_next_pull = False
            raise SyncFailed
        later = sorted((revision, id) for id, revision in self._revisions.items() if revision > since)
        return RemoteChanges([self.stored[id] for _, id in later], self._latest_revision)
