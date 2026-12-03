from collections.abc import Sequence
from dataclasses import replace

from .store import TodoStore
from .todo import Changes, TodoChange, normalize_title


class AcceptChanges:
    """Store the to-dos an app sends. The change the server receives last wins, so there is no merging here."""

    def __init__(self, store: TodoStore) -> None:
        self._store = store

    def __call__(self, changes: Sequence[TodoChange]) -> Changes:
        # Check every title before storing anything: one invalid to-do rejects the whole request.
        normalized = [replace(change, title=normalize_title(change.title)) for change in changes]
        return self._store.apply(normalized)


class GetChanges:
    """The to-dos changed after the revision an app already has."""

    def __init__(self, store: TodoStore) -> None:
        self._store = store

    def __call__(self, since: int) -> Changes:
        return self._store.changes_since(since)
