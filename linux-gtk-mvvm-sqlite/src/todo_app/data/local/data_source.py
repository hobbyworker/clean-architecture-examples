from collections.abc import AsyncIterator, Sequence
from typing import Protocol
from uuid import UUID

from todo_app.domain import Todo


class TodoLocalDataSource(Protocol):
    """The device database as the repository sees it: the to-dos, their pending marks, and the sync cursor."""

    def observe(self) -> AsyncIterator[list[Todo]]:
        """The to-dos that are not deleted, most recently changed first, sent again after every write."""
        ...

    async def get(self, id: UUID) -> Todo | None: ...

    async def save(self, todo: Todo) -> None:
        """Saves the to-do and marks it pending."""
        ...

    async def pending(self) -> list[Todo]:
        """The to-dos marked pending, deleted ones included."""
        ...

    async def clear_pending(self, sent: Sequence[Todo]) -> None:
        """Clears the pending mark of each sent to-do, unless it changed again while it was being sent."""
        ...

    async def cursor(self) -> int:
        """The latest revision this device has brought in from the server."""
        ...

    async def apply(self, todos: Sequence[Todo], latest_revision: int) -> None:
        """Writes the to-dos from the server, except those pending on this device, then stores the new cursor."""
        ...
