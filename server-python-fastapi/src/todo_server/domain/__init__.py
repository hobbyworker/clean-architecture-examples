"""The domain: the to-do, its title rule, the store contract, and the use cases. Plain Python only."""

from .errors import InvalidTitle, TodoError
from .store import TodoStore
from .todo import MAX_TITLE_LENGTH, Changes, Todo, TodoChange, normalize_title
from .use_cases import AcceptChanges, GetChanges

__all__ = [
    "MAX_TITLE_LENGTH",
    "AcceptChanges",
    "Changes",
    "GetChanges",
    "InvalidTitle",
    "Todo",
    "TodoChange",
    "TodoError",
    "TodoStore",
    "normalize_title",
]
