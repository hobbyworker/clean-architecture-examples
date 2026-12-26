from __future__ import annotations

import asyncio
from pathlib import Path
from uuid import uuid4

from fakes import FakeClock
from todo_app.data import OfflineFirstTodoRepository, SqlAlchemyTodoLocalDataSource, TodoRemoteDataSource
from todo_app.domain import AddTodo, DeleteTodo, ObserveTodos, RenameTodo, SetTodoDone, SyncTodos, Todo


class Device:
    """One copy of the app: its own database and repository, and the use cases wired the way the app wires them."""

    def __init__(self, remote: TodoRemoteDataSource, clock: FakeClock, path: str | Path = ":memory:") -> None:
        self.local = SqlAlchemyTodoLocalDataSource(path)
        repository = OfflineFirstTodoRepository(self.local, remote)
        self.add = AddTodo(repository, clock, uuid4)
        self.rename = RenameTodo(repository, clock)
        self.set_done = SetTodoDone(repository, clock)
        self.delete = DeleteTodo(repository, clock)
        self.sync = SyncTodos(repository)
        self._observe = ObserveTodos(repository)

    async def list(self) -> list[Todo]:
        """What the window would show now: the first list the repository sends."""
        lists = self._observe()
        try:
            async with asyncio.timeout(10):
                return await anext(lists)
        finally:
            await lists.aclose()

    async def titles(self) -> list[str]:
        return [todo.title for todo in await self.list()]

    def __enter__(self) -> Device:
        return self

    def __exit__(self, *_: object) -> None:
        self.local.close()
