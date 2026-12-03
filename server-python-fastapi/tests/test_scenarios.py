"""The server scenarios of spec/scenarios.md (S1–S11), through the HTTP routes, on a fresh database each time."""

import json
import uuid
from pathlib import Path
from typing import Any

import pytest
from fastapi.testclient import TestClient

from todo_server.container import AppContainer


@pytest.fixture
def client(tmp_path: Path) -> TestClient:
    return TestClient(AppContainer(tmp_path / "todo.db").app)


def change(title: str = "Buy milk", *, todo_id: str | None = None, deleted: bool = False) -> dict[str, Any]:
    return {
        "id": todo_id or str(uuid.uuid4()),
        "title": title,
        "isDone": False,
        "updatedAt": "2026-12-03T10:15:30.123Z",
        "deleted": deleted,
    }


def push(client: TestClient, *changes: dict[str, Any]) -> Any:
    return client.post("/todos/changes", json={"changes": list(changes)})


def stored(client: TestClient, since: int = 0) -> dict[str, Any]:
    response = client.get("/todos/changes", params={"since": since})
    assert response.status_code == 200
    return response.json()


def test_s1_empty_server(client: TestClient) -> None:
    assert stored(client) == {"changes": [], "latestRevision": 0}


def test_s2_push_one(client: TestClient) -> None:
    sent = change()
    response = push(client, sent)
    assert response.status_code == 200
    assert response.json() == {"changes": [{**sent, "revision": 1}], "latestRevision": 1}
    assert stored(client) == {"changes": [{**sent, "revision": 1}], "latestRevision": 1}


def test_s3_title_is_trimmed(client: TestClient) -> None:
    response = push(client, change("  Buy milk  "))
    assert response.json()["changes"][0]["title"] == "Buy milk"
    assert stored(client)["changes"][0]["title"] == "Buy milk"


def test_s4_one_blank_title_rejects_the_request(client: TestClient) -> None:
    response = push(client, change("Buy milk"), change("   "))
    assert response.status_code == 400
    assert response.json()["error"]["code"] == "invalid_title"
    assert stored(client) == {"changes": [], "latestRevision": 0}


@pytest.mark.parametrize("letter", ["가", "😀"])
def test_s5_title_length_counts_code_points(client: TestClient, letter: str) -> None:
    assert push(client, change(letter * 200)).status_code == 200
    response = push(client, change(letter * 201))
    assert response.status_code == 400
    assert response.json()["error"]["code"] == "invalid_title"


def test_s6_the_change_received_last_wins(client: TestClient) -> None:
    todo_id = str(uuid.uuid4())
    push(client, change("First", todo_id=todo_id))
    push(client, change("Second", todo_id=todo_id))
    body = stored(client)
    assert [(todo["title"], todo["revision"]) for todo in body["changes"]] == [("Second", 2)]


def test_s7_since_returns_only_later_changes(client: TestClient) -> None:
    for title in ("One", "Two", "Three"):
        push(client, change(title))
    body = stored(client, since=2)
    assert [(todo["title"], todo["revision"]) for todo in body["changes"]] == [("Three", 3)]
    assert body["latestRevision"] == 3


def test_s8_a_deletion_is_kept(client: TestClient) -> None:
    push(client, change(deleted=True))
    assert stored(client)["changes"][0]["deleted"] is True


def _without_title() -> dict[str, Any]:
    todo = change()
    del todo["title"]
    return todo


@pytest.mark.parametrize(
    "body",
    [
        {"changes": [_without_title()]},
        {"changes": [{**change(), "color": "red"}]},
        {"changes": [change(todo_id="not-a-uuid")]},
        {"changes": [{**change(), "isDone": "yes"}]},
        {"changes": [{**change(), "updatedAt": "2026-12-03T10:15:30"}]},
        {"changes": []},
        {"changes": [change()], "extra": True},
        {"changes": [change(todo_id="{0b7e3c1e-5d4a-4f6b-9a1c-2e3f4a5b6c7d}")]},
        {"changes": [{**change(), "updatedAt": "2026-12-03 10:15:30.123Z"}]},
        {"changes": [{**change(), "updatedAt": "0001-01-01T00:00:00+01:00"}]},
    ],
    ids=[
        "missing field",
        "extra field",
        "bad id",
        "isDone not boolean",
        "time without zone",
        "empty",
        "extra key",
        "id in braces",
        "space for T",
        "before year 1 in UTC",
    ],
)
def test_s9_invalid_requests(client: TestClient, body: dict[str, Any]) -> None:
    response = client.post("/todos/changes", json=body)
    assert response.status_code == 400
    assert response.json()["error"]["code"] == "invalid_request"
    assert stored(client) == {"changes": [], "latestRevision": 0}


def test_s9_an_unpaired_surrogate_in_a_title(client: TestClient) -> None:
    # json.dumps writes the lone surrogate as the escape \ud800, which is how an app could send it.
    body = json.dumps({"changes": [change("Tea\ud800")]})
    response = client.post("/todos/changes", content=body, headers={"Content-Type": "application/json"})
    assert response.status_code == 400
    assert response.json()["error"]["code"] == "invalid_request"
    assert stored(client) == {"changes": [], "latestRevision": 0}


@pytest.mark.parametrize("query", ["since=-1", "since=abc", "since=9223372036854775808", "since=1&since=2"])
def test_s10_bad_since(client: TestClient, query: str) -> None:
    response = client.get(f"/todos/changes?{query}")
    assert response.status_code == 400
    assert response.json()["error"]["code"] == "invalid_request"


def test_s11_health(client: TestClient) -> None:
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_updated_at_comes_back_in_utc(client: TestClient) -> None:
    sent = {**change(), "updatedAt": "2026-12-03T19:15:30.123+09:00"}
    assert push(client, sent).json()["changes"][0]["updatedAt"] == "2026-12-03T10:15:30.123Z"


def test_the_list_survives_a_restart(tmp_path: Path) -> None:
    database = tmp_path / "todo.db"
    push(TestClient(AppContainer(database).app), change("Kept"))
    body = stored(TestClient(AppContainer(database).app))
    assert [todo["title"] for todo in body["changes"]] == ["Kept"]
