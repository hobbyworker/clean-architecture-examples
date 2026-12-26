"""`TodoMapper`: turns the three models of a to-do into one another.

They are the database model (`TodoRecord`), the domain `Todo`, and the API model (`TodoDTO`). Each stays in its own
place; only this module knows all three.
"""

import re
from datetime import UTC, datetime, timedelta
from uuid import UUID

from todo_app.data.local.record import TodoRecord
from todo_app.data.remote.api import TodoDTO
from todo_app.data.remote.data_source import RemoteChanges
from todo_app.domain import SyncFailed, Todo

_EPOCH = datetime(1970, 1, 1, tzinfo=UTC)
_MILLISECOND = timedelta(milliseconds=1)
_TIME = re.compile(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d\.\d{3}Z", re.ASCII)

# Database model ↔ Todo


def record_to_todo(record: TodoRecord) -> Todo:
    return Todo(
        id=record.id,
        title=record.title,
        is_done=record.is_done,
        updated_at=_EPOCH + record.updated_at * _MILLISECOND,
        deleted=record.deleted,
    )


def write_todo(todo: Todo, record: TodoRecord) -> None:
    """Writes the to-do into a record, new or read from the database. The pending mark is not the to-do's: it stays."""
    record.id = todo.id
    record.title = todo.title
    record.is_done = todo.is_done
    record.updated_at = (todo.updated_at - _EPOCH) // _MILLISECOND
    record.deleted = todo.deleted


# Todo ↔ API model


def todo_to_dto(todo: Todo) -> TodoDTO:
    return {
        "id": str(todo.id),  # lowercase, as the API wants it
        "title": todo.title,
        "isDone": todo.is_done,
        "updatedAt": _time_to_text(todo.updated_at),
        "deleted": todo.deleted,
    }


def dto_to_changes(answer: object) -> RemoteChanges:
    """What the server answered, checked field by field: JSON carries no types of its own.

    Raises SyncFailed when it is not what the API promises.
    """
    match answer:
        case {"changes": list(changes), "latestRevision": int(latest_revision)}:
            return RemoteChanges([_dto_to_todo(change) for change in changes], latest_revision)
        case _:
            raise SyncFailed("The server's answer is not the API's.")


def _dto_to_todo(dto: object) -> Todo:
    match dto:
        case {
            "id": str(id),
            "title": str(title),
            "isDone": bool(is_done),
            "updatedAt": str(updated_at),
            "deleted": bool(deleted),
        } if _TIME.fullmatch(updated_at):
            try:
                return Todo(UUID(id), title, is_done, datetime.fromisoformat(updated_at), deleted)
            except ValueError as error:  # an id or a date that does not exist
                raise SyncFailed("The server sent something that is not a to-do of the API.") from error
        case _:
            raise SyncFailed("The server sent something that is not a to-do of the API.")


def _time_to_text(value: datetime) -> str:
    """UTC with milliseconds and a Z, the form the API uses: 2026-12-03T10:15:30.123Z."""
    return value.astimezone(UTC).isoformat(timespec="milliseconds").replace("+00:00", "Z")
