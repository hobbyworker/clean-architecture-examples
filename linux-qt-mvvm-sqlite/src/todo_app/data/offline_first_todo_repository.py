import asyncio
from collections.abc import AsyncIterator
from itertools import batched
from uuid import UUID

from todo_app.data.local.data_source import TodoLocalDataSource
from todo_app.data.remote.data_source import TodoRemoteDataSource
from todo_app.domain import Todo

PUSH_LIMIT = 500
"""The most to-dos the server takes in one push: its limit (spec/openapi.yaml)."""


class OfflineFirstTodoRepository:
    """`TodoRepository` with the device database as the source of truth.

    The window reads only the local database and never waits for the server. `sync` sends the pending changes, at most
    `PUSH_LIMIT` in one push, then brings in the changes other devices made (spec/README.md, Sync). Only one sync runs
    at a time: a second call joins the one running. While a sync waits for the server, `save` can still run; the
    pending marks then keep the new change safe for the next sync.
    """

    def __init__(self, local: TodoLocalDataSource, remote: TodoRemoteDataSource) -> None:
        self._local = local
        self._remote = remote
        self._running: asyncio.Task[None] | None = None

    def observe(self) -> AsyncIterator[list[Todo]]:
        return self._local.observe()

    async def get(self, id: UUID) -> Todo | None:
        return await self._local.get(id)

    async def save(self, todo: Todo) -> None:
        await self._local.save(todo)

    async def sync(self) -> None:
        if self._running is None or self._running.done():
            self._running = asyncio.create_task(self._push_then_pull())
        # Shielded: a caller that goes away does not take the sync from the others waiting for it.
        await asyncio.shield(self._running)

    async def _push_then_pull(self) -> None:
        # What one push cannot carry goes out in several. Each push clears its own marks, so a failure part way loses
        # nothing: the next sync sends only what is still pending.
        for batch in batched(await self._local.pending(), PUSH_LIMIT):
            await self._remote.push(batch)
            await self._local.clear_pending(batch)
        # A failure here leaves the cursor where it was: the next sync asks again from there.
        changes = await self._remote.changes(await self._local.cursor())
        await self._local.apply(changes.todos, changes.latest_revision)
