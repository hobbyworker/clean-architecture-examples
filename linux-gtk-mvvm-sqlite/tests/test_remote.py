"""The HTTP side: the JSON the app sends matches spec/openapi.yaml, and the requests go where they should. A small
server on this computer answers, so these tests need no network."""

import json
from collections.abc import Iterator
from datetime import UTC, datetime
from http.server import BaseHTTPRequestHandler, HTTPServer
from threading import Thread
from uuid import UUID

import pytest

from todo_app.data import HttpTodoRemoteDataSource
from todo_app.domain import SyncFailed, Todo

TODO = Todo(
    UUID("0B9C7E3A-2D4F-4B1C-9E8A-7F6D5C4B3A21"),
    "우유 사기",
    False,
    datetime(2026, 12, 3, 10, 15, 30, 123000, tzinfo=UTC),
    False,
)
CHANGE = {
    "id": "0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21",
    "title": "우유 사기",
    "isDone": False,
    "updatedAt": "2026-12-03T10:15:30.123Z",
    "deleted": False,
}


class Stub:
    """Answers every request with one answer, and remembers what was sent."""

    def __init__(self) -> None:
        self.status, self.answer = 200, ""
        self.method = self.path = self.content_type = self.body = None
        stub = self

        class Handler(BaseHTTPRequestHandler):
            def do_GET(self) -> None:
                stub.method, stub.path = self.command, self.path
                stub.content_type = self.headers.get("Content-Type")
                stub.body = self.rfile.read(int(self.headers.get("Content-Length", 0)))
                self.send_response(stub.status)
                self.end_headers()
                self.wfile.write(stub.answer.encode())

            do_POST = do_GET

            def log_message(self, *_: object) -> None:
                pass

        self.server = HTTPServer(("127.0.0.1", 0), Handler)
        self.url = f"http://127.0.0.1:{self.server.server_port}"


@pytest.fixture
def stub() -> Iterator[Stub]:
    stub = Stub()
    Thread(target=stub.server.serve_forever, daemon=True).start()
    yield stub
    stub.server.shutdown()
    stub.server.server_close()


async def test_push_posts_the_changes_in_the_api_form_and_reads_the_answer(stub: Stub):
    stub.answer = json.dumps({"changes": [CHANGE | {"revision": 7}], "latestRevision": 7})
    changes = await HttpTodoRemoteDataSource(stub.url).push([TODO])
    assert (stub.method, stub.path, stub.content_type) == ("POST", "/todos/changes", "application/json")
    assert json.loads(stub.body) == {"changes": [CHANGE]}
    assert (changes.todos, changes.latest_revision) == ([TODO], 7)


async def test_changes_asks_for_the_changes_after_the_cursor(stub: Stub):
    stub.answer = '{"changes":[],"latestRevision":3}'
    changes = await HttpTodoRemoteDataSource(stub.url + "/").changes(3)
    assert (stub.method, stub.path) == ("GET", "/todos/changes?since=3")
    assert (changes.todos, changes.latest_revision) == ([], 3)


@pytest.mark.parametrize(
    ("status", "answer"),
    [
        (400, '{"error":{"code":"invalid_request","message":"bad"}}'),
        (200, '{"changes":[{"id":"0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21"}],"latestRevision":1}'),
        (200, json.dumps({"changes": [CHANGE | {"id": "not an id"}], "latestRevision": 1})),
        (200, json.dumps({"changes": [CHANGE | {"updatedAt": "2026-13-03T10:15:30.123Z"}], "latestRevision": 1})),
        (200, "not JSON"),
    ],
    ids=["refused", "missing fields", "bad id", "no such date", "not JSON"],
)
async def test_an_answer_that_is_not_the_apis_is_a_sync_failure(stub: Stub, status: int, answer: str):
    stub.status, stub.answer = status, answer
    with pytest.raises(SyncFailed):
        await HttpTodoRemoteDataSource(stub.url).changes(0)


async def test_no_server_is_a_sync_failure():
    with pytest.raises(SyncFailed):
        await HttpTodoRemoteDataSource("http://127.0.0.1:9").changes(0)
