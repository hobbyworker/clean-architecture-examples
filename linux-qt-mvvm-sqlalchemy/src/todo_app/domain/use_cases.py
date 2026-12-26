"""The use cases of spec/README.md, one action each.

The clock and new ids are passed in by the composition root, so the domain has no hidden inputs and the tests can fix
them.
"""

from collections.abc import AsyncIterator, Callable
from dataclasses import replace
from datetime import datetime
from uuid import UUID

from .errors import NotFound
from .repository import TodoRepository
from .todo import Todo, normalize_title

type Clock = Callable[[], datetime]


class ObserveTodos:
    def __init__(self, repository: TodoRepository) -> None:
        self._repository = repository

    def __call__(self) -> AsyncIterator[list[Todo]]:
        return self._repository.observe()


class AddTodo:
    def __init__(self, repository: TodoRepository, now: Clock, new_id: Callable[[], UUID]) -> None:
        self._repository = repository
        self._now = now
        self._new_id = new_id

    async def __call__(self, title: str) -> Todo:
        todo = Todo(self._new_id(), normalize_title(title), is_done=False, updated_at=self._now(), deleted=False)
        await self._repository.save(todo)
        return todo


class RenameTodo:
    def __init__(self, repository: TodoRepository, now: Clock) -> None:
        self._repository = repository
        self._now = now

    async def __call__(self, id: UUID, title: str) -> None:
        normalized = normalize_title(title)
        todo = await _existing(self._repository, id)
        await self._repository.save(replace(todo, title=normalized, updated_at=self._now()))


class SetTodoDone:
    def __init__(self, repository: TodoRepository, now: Clock) -> None:
        self._repository = repository
        self._now = now

    async def __call__(self, id: UUID, is_done: bool) -> None:
        todo = await _existing(self._repository, id)
        await self._repository.save(replace(todo, is_done=is_done, updated_at=self._now()))


class DeleteTodo:
    def __init__(self, repository: TodoRepository, now: Clock) -> None:
        self._repository = repository
        self._now = now

    async def __call__(self, id: UUID) -> None:
        todo = await _existing(self._repository, id)
        await self._repository.save(replace(todo, deleted=True, updated_at=self._now()))


class SyncTodos:
    def __init__(self, repository: TodoRepository) -> None:
        self._repository = repository

    async def __call__(self) -> None:
        await self._repository.sync()


async def _existing(repository: TodoRepository, id: UUID) -> Todo:
    """A to-do the user can still change: it exists and is not deleted."""
    todo = await repository.get(id)
    if todo is None or todo.deleted:
        raise NotFound(str(id))
    return todo
