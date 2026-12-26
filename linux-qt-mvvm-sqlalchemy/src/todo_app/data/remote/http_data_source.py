import asyncio
import http.client
import json
import urllib.request
from collections.abc import Sequence

from todo_app.data import mapper
from todo_app.data.remote.api import PushDTO
from todo_app.data.remote.data_source import RemoteChanges
from todo_app.domain import SyncFailed, Todo

_TIMEOUT = 10  # seconds


class HttpTodoRemoteDataSource:
    """`TodoRemoteDataSource` over HTTP, with nothing but the standard library.

    `urllib` waits for its answer, so each request runs on a thread of its own and the window's thread goes on. Every
    way the exchange can fail (no connection, a timeout, an answer that is not 200, JSON that is not the API's) leaves
    as SyncFailed, so no HTTP or JSON exception crosses the layer.
    """

    def __init__(self, server_url: str) -> None:
        self._changes_url = server_url.rstrip("/") + "/todos/changes"

    async def push(self, todos: Sequence[Todo]) -> RemoteChanges:
        body: PushDTO = {"changes": [mapper.todo_to_dto(todo) for todo in todos]}
        return await self._send(
            urllib.request.Request(
                self._changes_url,
                data=json.dumps(body).encode(),
                headers={"Content-Type": "application/json"},
                method="POST",
            )
        )

    async def changes(self, since: int) -> RemoteChanges:
        return await self._send(urllib.request.Request(f"{self._changes_url}?since={since}"))

    async def _send(self, request: urllib.request.Request) -> RemoteChanges:
        return await asyncio.to_thread(self._exchange, request)

    @staticmethod
    def _exchange(request: urllib.request.Request) -> RemoteChanges:
        try:
            with urllib.request.urlopen(request, timeout=_TIMEOUT) as response:
                if response.status != 200:
                    raise SyncFailed(f"The server answered {response.status}.")
                answer = json.load(response)
        except (OSError, http.client.HTTPException, ValueError) as error:
            # No connection, no answer in time, an answer of 400 or more (all OSError), or not JSON (ValueError).
            raise SyncFailed(str(error)) from error
        return mapper.dto_to_changes(answer)
