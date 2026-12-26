"""The composition root (`AppContainer`): the only module that knows Domain and Data, and the only place that knows
which database and which server are behind the window. It also hands the domain its clock and new ids."""

import os
from datetime import UTC, datetime
from pathlib import Path
from uuid import uuid4

from todo_app.data import (
    HttpTodoRemoteDataSource,
    OfflineFirstTodoRepository,
    SqlAlchemyTodoLocalDataSource,
    TodoLocalDataSource,
    TodoRemoteDataSource,
)
from todo_app.domain import AddTodo, DeleteTodo, ObserveTodos, RenameTodo, SetTodoDone, SyncTodos
from todo_app.presentation import TodoListViewModel


class AppContainer:
    def __init__(self, local: TodoLocalDataSource, remote: TodoRemoteDataSource) -> None:
        repository = OfflineFirstTodoRepository(local, remote)
        self.todo_list_view_model = TodoListViewModel(
            ObserveTodos(repository),
            AddTodo(repository, _now, uuid4),
            RenameTodo(repository, _now),
            SetTodoDone(repository, _now),
            DeleteTodo(repository, _now),
            SyncTodos(repository),
        )

    @classmethod
    def live(cls, app_name: str) -> AppContainer:
        """The app as it runs: the database in ~/.local/share/<app name> (or under XDG_DATA_HOME); the server from the
        environment variable TODO_SERVER_URL, else http://127.0.0.1:8000."""
        data_home = os.environ.get("XDG_DATA_HOME") or Path.home() / ".local" / "share"
        folder = Path(data_home) / app_name
        folder.mkdir(parents=True, exist_ok=True)
        # A sample stops here when the database cannot be opened; a real app would explain and offer to start over.
        local = SqlAlchemyTodoLocalDataSource(folder / "Todo.db")
        remote = HttpTodoRemoteDataSource(os.environ.get("TODO_SERVER_URL") or "http://127.0.0.1:8000")
        return cls(local, remote)


def _now() -> datetime:
    return datetime.now(UTC)
