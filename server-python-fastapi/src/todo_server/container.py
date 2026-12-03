"""The composition root (`AppContainer`): the only module that knows the concrete classes and wires them."""

import os
from pathlib import Path

import uvicorn
from fastapi import FastAPI

from todo_server.data import SqliteTodoStore
from todo_server.domain import AcceptChanges, GetChanges
from todo_server.web import build_app


class AppContainer:
    def __init__(self, database: Path) -> None:
        store = SqliteTodoStore(database)
        self.accept_changes = AcceptChanges(store)
        self.get_changes = GetChanges(store)
        self.app = build_app(self.accept_changes, self.get_changes)


def create_app() -> FastAPI:
    """For `uvicorn --factory`. The database file comes from TODO_DB (default: todo.db in the current folder)."""
    return AppContainer(Path(os.environ.get("TODO_DB", "todo.db"))).app


def main() -> None:
    """`todo-server`: serve on 127.0.0.1, port PORT (default 8000)."""
    uvicorn.run(create_app(), host="127.0.0.1", port=int(os.environ.get("PORT", "8000")))
