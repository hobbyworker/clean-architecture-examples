import asyncio
import sqlite3
from collections.abc import AsyncIterator, Callable, Sequence
from concurrent.futures import ThreadPoolExecutor
from dataclasses import asdict
from pathlib import Path
from uuid import UUID

from todo_app.data import mapper
from todo_app.data.local.record import TodoRecord
from todo_app.domain import Todo

# The database has one version, so its tables are made here rather than by migrations.
_SCHEMA = """
CREATE TABLE IF NOT EXISTS todos (
    id         TEXT PRIMARY KEY NOT NULL,
    title      TEXT    NOT NULL,
    is_done    INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    deleted    INTEGER NOT NULL,
    pending    INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS sync_state (
    id     INTEGER PRIMARY KEY CHECK (id = 1),
    cursor INTEGER NOT NULL
);
"""

_COLUMNS = "id, title, is_done, updated_at, deleted"


class SqliteTodoLocalDataSource:
    """`TodoLocalDataSource` on SQLite, in SQL.

    One thread does all the work over one connection, an operation at a time. SQLite answers synchronously, so the
    window's thread would otherwise wait on the disk. Only `Todo` values leave: rows never cross a layer. The lists
    for the observers are read on that thread too, right after each write, so an observer never receives an older list
    after a newer one.
    """

    def __init__(self, path: str | Path) -> None:
        self._observers: list[asyncio.Queue[list[Todo]]] = []
        self._thread = ThreadPoolExecutor(max_workers=1, thread_name_prefix="todo-database")
        # Opened on the thread that uses it: sqlite3 refuses a connection used from any other.
        self._db = self._thread.submit(self._open, path).result()

    @staticmethod
    def _open(path: str | Path) -> sqlite3.Connection:
        db = sqlite3.connect(path)
        db.executescript(_SCHEMA)
        return db

    def close(self) -> None:
        """Closes the database. The app keeps it open for as long as it runs; the tests close theirs."""
        self._thread.submit(self._db.close).result()
        self._thread.shutdown()

    async def observe(self) -> AsyncIterator[list[Todo]]:
        # Only the newest list matters, so each observer has room for one: a new list takes the place of an unread one.
        lists: asyncio.Queue[list[Todo]] = asyncio.Queue(maxsize=1)
        self._observers.append(lists)
        try:
            await self._perform(self._publish_with(lambda: None))
            while True:
                yield await lists.get()
        finally:
            self._observers.remove(lists)

    async def get(self, id: UUID) -> Todo | None:
        def work() -> Todo | None:
            found = self._read(f"SELECT {_COLUMNS} FROM todos WHERE id = ?", (str(id),))
            return found[0] if found else None

        return await self._perform(work)

    async def save(self, todo: Todo) -> None:
        def work() -> None:
            with self._db:
                self._db.execute(
                    """
                    INSERT INTO todos (id, title, is_done, updated_at, deleted, pending)
                    VALUES (:id, :title, :is_done, :updated_at, :deleted, 1)
                    ON CONFLICT (id) DO UPDATE SET
                        title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
                        deleted = excluded.deleted, pending = 1
                    """,
                    asdict(mapper.todo_to_record(todo)),
                )

        await self._perform(self._publish_with(work))

    async def pending(self) -> list[Todo]:
        return await self._perform(lambda: self._read(f"SELECT {_COLUMNS} FROM todos WHERE pending = 1"))

    async def clear_pending(self, sent: Sequence[Todo]) -> None:
        def work() -> None:
            with self._db:
                # A to-do changed again while it was being sent no longer matches what was sent: it stays pending.
                self._db.executemany(
                    """
                    UPDATE todos SET pending = 0
                    WHERE id = :id AND title = :title AND is_done = :is_done AND updated_at = :updated_at
                        AND deleted = :deleted
                    """,
                    [asdict(mapper.todo_to_record(todo)) for todo in sent],
                )

        await self._perform(work)

    async def cursor(self) -> int:
        def work() -> int:
            row = self._db.execute("SELECT cursor FROM sync_state WHERE id = 1").fetchone()
            return row[0] if row else 0

        return await self._perform(work)

    async def apply(self, todos: Sequence[Todo], latest_revision: int) -> None:
        def work() -> None:
            # One transaction (`with`): the to-dos and the cursor are stored together or not at all.
            with self._db:
                # A change made on this device and not yet sent wins (the WHERE): it will reach the server after this.
                self._db.executemany(
                    """
                    INSERT INTO todos (id, title, is_done, updated_at, deleted, pending)
                    VALUES (:id, :title, :is_done, :updated_at, :deleted, 0)
                    ON CONFLICT (id) DO UPDATE SET
                        title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
                        deleted = excluded.deleted
                    WHERE todos.pending = 0
                    """,
                    [asdict(mapper.todo_to_record(todo)) for todo in todos],
                )
                self._db.execute(
                    """
                    INSERT INTO sync_state (id, cursor) VALUES (1, ?)
                    ON CONFLICT (id) DO UPDATE SET cursor = excluded.cursor
                    """,
                    (latest_revision,),
                )

        await self._perform(self._publish_with(work))

    async def _perform[T](self, work: Callable[[], T]) -> T:
        """The one way in: `work` runs on the database's thread, after everything asked for before it."""
        return await asyncio.get_running_loop().run_in_executor(self._thread, work)

    def _publish_with(self, write: Callable[[], None]) -> Callable[[], None]:
        """`write`, then the list as it is now to every observer, back on the caller's event loop."""
        loop = asyncio.get_running_loop()

        def work() -> None:
            write()
            todos = self._read(f"SELECT {_COLUMNS} FROM todos WHERE deleted = 0 ORDER BY updated_at DESC")
            loop.call_soon_threadsafe(self._send, todos)

        return work

    def _send(self, todos: list[Todo]) -> None:
        for lists in self._observers:
            if lists.full():
                lists.get_nowait()
            lists.put_nowait(todos)

    def _read(self, sql: str, parameters: Sequence[object] = ()) -> list[Todo]:
        return [mapper.record_to_todo(TodoRecord(*row)) for row in self._db.execute(sql, parameters)]
