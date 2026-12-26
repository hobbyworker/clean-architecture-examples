import asyncio
from collections.abc import AsyncIterator, Callable, Sequence
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from uuid import UUID

from sqlalchemy import URL, create_engine, select
from sqlalchemy.orm import Session

from todo_app.data import mapper
from todo_app.data.local.record import Record, SyncStateRecord, TodoRecord
from todo_app.domain import Todo


class SqlAlchemyTodoLocalDataSource:
    """`TodoLocalDataSource` on SQLAlchemy and SQLite.

    One thread does all the work, an operation at a time, each with a session of its own. SQLite answers
    synchronously, so the window's thread would otherwise wait on the disk. Only `Todo` values leave: records never
    cross a layer. The lists for the observers are read on that thread too, right after each write, so an observer
    never receives an older list after a newer one.
    """

    def __init__(self, path: str | Path) -> None:
        self._observers: list[asyncio.Queue[list[Todo]]] = []
        self._thread = ThreadPoolExecutor(max_workers=1, thread_name_prefix="todo-database")
        self._engine = create_engine(URL.create("sqlite", database=str(path)))
        self._thread.submit(Record.metadata.create_all, self._engine).result()

    def close(self) -> None:
        """Closes the database. The app keeps it open for as long as it runs; the tests close theirs."""
        self._thread.submit(self._engine.dispose).result()
        self._thread.shutdown()

    async def observe(self) -> AsyncIterator[list[Todo]]:
        # Only the newest list matters, so each observer has room for one: a new list takes the place of an unread one.
        lists: asyncio.Queue[list[Todo]] = asyncio.Queue(maxsize=1)
        self._observers.append(lists)
        try:
            await self._perform(self._publish_with(lambda session: None))
            while True:
                yield await lists.get()
        finally:
            self._observers.remove(lists)

    async def get(self, id: UUID) -> Todo | None:
        def work(session: Session) -> Todo | None:
            record = session.get(TodoRecord, id)
            return mapper.record_to_todo(record) if record else None

        return await self._perform(work)

    async def save(self, todo: Todo) -> None:
        def work(session: Session) -> None:
            record = session.get(TodoRecord, todo.id) or TodoRecord()
            mapper.write_todo(todo, record)
            record.pending = True
            session.add(record)

        await self._perform(self._publish_with(work))

    async def pending(self) -> list[Todo]:
        def work(session: Session) -> list[Todo]:
            changed_here = select(TodoRecord).filter_by(pending=True)
            return [mapper.record_to_todo(record) for record in session.scalars(changed_here)]

        return await self._perform(work)

    async def clear_pending(self, sent: Sequence[Todo]) -> None:
        def work(session: Session) -> None:
            for todo in sent:
                record = session.get(TodoRecord, todo.id)
                # A to-do changed again while it was being sent no longer matches what was sent: it stays pending.
                if record and mapper.record_to_todo(record) == todo:
                    record.pending = False

        await self._perform(work)

    async def cursor(self) -> int:
        def work(session: Session) -> int:
            state = session.get(SyncStateRecord, SyncStateRecord.THE_ONLY)
            return state.cursor if state else 0

        return await self._perform(work)

    async def apply(self, todos: Sequence[Todo], latest_revision: int) -> None:
        def work(session: Session) -> None:
            for todo in todos:
                record = session.get(TodoRecord, todo.id) or TodoRecord(pending=False)
                # A change made on this device and not yet sent wins: it will reach the server after this one.
                if not record.pending:
                    mapper.write_todo(todo, record)
                    session.add(record)
            # merge inserts the one row or updates it. It is committed with the to-dos: both are stored, or neither.
            session.merge(SyncStateRecord(id=SyncStateRecord.THE_ONLY, cursor=latest_revision))

        await self._perform(self._publish_with(work))

    async def _perform[T](self, work: Callable[[Session], T]) -> T:
        """The one way in: `work` runs on the database's thread, after everything asked for before it, in a session
        that is committed when it returns and rolled back when it fails."""

        def in_a_session() -> T:
            with Session(self._engine) as session:
                result = work(session)
                session.commit()
                return result

        return await asyncio.get_running_loop().run_in_executor(self._thread, in_a_session)

    def _publish_with(self, write: Callable[[Session], None]) -> Callable[[Session], None]:
        """`write`, then the list as it is now to every observer, back on the caller's event loop."""
        loop = asyncio.get_running_loop()

        def work(session: Session) -> None:
            write(session)
            session.commit()  # before the list is read: observers are never told of a write that failed
            visible = select(TodoRecord).filter_by(deleted=False).order_by(TodoRecord.updated_at.desc())
            todos = [mapper.record_to_todo(record) for record in session.scalars(visible)]
            loop.call_soon_threadsafe(self._send, todos)

        return work

    def _send(self, todos: list[Todo]) -> None:
        for lists in self._observers:
            if lists.full():
                lists.get_nowait()
            lists.put_nowait(todos)
