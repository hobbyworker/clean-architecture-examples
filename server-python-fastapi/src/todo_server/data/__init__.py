"""The data layer: the store contract implemented on SQLite."""

from .sqlite_store import SqliteTodoStore

__all__ = ["SqliteTodoStore"]
