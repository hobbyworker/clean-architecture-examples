from collections.abc import AsyncIterator
from typing import Protocol
from uuid import UUID

from .todo import Todo


class TodoRepository(Protocol):
    """The port: what the use cases need from storage. The data layer implements it; the domain never knows how."""

    def observe(self) -> AsyncIterator[list[Todo]]:
        """The to-dos that are not deleted, most recently changed first, sent again whenever they change."""
        ...

    async def get(self, id: UUID) -> Todo | None:
        """The to-do with this id, deleted or not; None when there is none."""
        ...

    async def save(self, todo: Todo) -> None:
        """Saves the to-do on this device and marks it pending, so the next sync sends it."""
        ...

    async def sync(self) -> None:
        """Sends the pending changes, then brings in the changes other devices made.

        Raises SyncFailed when the server could not be reached or refused the request.
        """
        ...
