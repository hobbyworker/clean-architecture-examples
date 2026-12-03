import sqlite3
from collections.abc import Sequence
from contextlib import closing
from datetime import UTC, datetime
from pathlib import Path
from uuid import UUID

from todo_server.domain import Changes, Todo, TodoChange

_SCHEMA = """
CREATE TABLE IF NOT EXISTS todos (
    id         TEXT PRIMARY KEY,
    title      TEXT    NOT NULL,
    is_done    INTEGER NOT NULL,
    updated_at TEXT    NOT NULL,
    deleted    INTEGER NOT NULL,
    revision   INTEGER NOT NULL UNIQUE
)
"""


def _time_to_text(value: datetime) -> str:
    """UTC with milliseconds and a Z, the form the API uses: 2026-12-03T10:15:30.123Z."""
    return value.astimezone(UTC).isoformat(timespec="milliseconds").replace("+00:00", "Z")


def _row_to_todo(row: sqlite3.Row) -> Todo:
    return Todo(
        id=UUID(row["id"]),
        title=row["title"],
        is_done=bool(row["is_done"]),
        updated_at=datetime.fromisoformat(row["updated_at"]),
        deleted=bool(row["deleted"]),
        revision=row["revision"],
    )


class SqliteTodoStore:
    """`TodoStore` on one SQLite file.

    Every call opens its own connection, so the store can be used from FastAPI's worker threads. A write takes
    SQLite's write lock before it reads the latest revision (BEGIN IMMEDIATE), so two requests can never give
    out the same revision. A read runs in one transaction, so the to-dos and the latest revision match.
    """

    def __init__(self, path: str | Path) -> None:
        self._path = str(path)
        with closing(self._connect()) as db:
            db.execute(_SCHEMA)

    def _connect(self) -> sqlite3.Connection:
        db = sqlite3.connect(self._path, isolation_level=None, timeout=10)
        db.row_factory = sqlite3.Row
        return db

    def apply(self, changes: Sequence[TodoChange]) -> Changes:
        with closing(self._connect()) as db:
            db.execute("BEGIN IMMEDIATE")
            try:
                revision = db.execute("SELECT COALESCE(MAX(revision), 0) FROM todos").fetchone()[0]
                stored: list[Todo] = []
                for change in changes:
                    revision += 1
                    todo = Todo(
                        id=change.id,
                        title=change.title,
                        is_done=change.is_done,
                        updated_at=change.updated_at,
                        deleted=change.deleted,
                        revision=revision,
                    )
                    db.execute(
                        """
                        INSERT INTO todos (id, title, is_done, updated_at, deleted, revision)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON CONFLICT (id) DO UPDATE SET
                            title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
                            deleted = excluded.deleted, revision = excluded.revision
                        """,
                        (str(todo.id), todo.title, int(todo.is_done), _time_to_text(todo.updated_at),
                         int(todo.deleted), todo.revision),
                    )
                    stored.append(todo)
                db.execute("COMMIT")
            except BaseException:
                db.execute("ROLLBACK")
                raise
        return Changes(todos=stored, latest_revision=revision)

    def changes_since(self, revision: int) -> Changes:
        with closing(self._connect()) as db:
            db.execute("BEGIN")
            try:
                rows = db.execute("SELECT * FROM todos WHERE revision > ? ORDER BY revision", (revision,)).fetchall()
                latest = db.execute("SELECT COALESCE(MAX(revision), 0) FROM todos").fetchone()[0]
            finally:
                db.execute("COMMIT")
        return Changes(todos=[_row_to_todo(row) for row in rows], latest_revision=latest)
