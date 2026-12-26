from collections.abc import Sequence
from dataclasses import dataclass
from typing import Protocol

from todo_app.domain import Todo


@dataclass(frozen=True, slots=True)
class RemoteChanges:
    """What the server answers: to-dos and the latest revision on the server."""

    todos: list[Todo]
    latest_revision: int


class TodoRemoteDataSource(Protocol):
    """The server API (spec/openapi.yaml) as the repository sees it. Every failure is SyncFailed."""

    async def push(self, todos: Sequence[Todo]) -> RemoteChanges:
        """`POST /todos/changes`: sends changed to-dos, whole. The server receives them in this order."""
        ...

    async def changes(self, since: int) -> RemoteChanges:
        """`GET /todos/changes?since=`: the to-dos changed after the revision, deleted ones included."""
        ...
