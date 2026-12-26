"""The domain: the to-do, its title rule, the repository contract, and the use cases. Plain Python only."""

from .errors import InvalidTitle, NotFound, SyncFailed, TodoError
from .repository import TodoRepository
from .todo import MAX_TITLE_LENGTH, Todo, normalize_title
from .use_cases import AddTodo, DeleteTodo, ObserveTodos, RenameTodo, SetTodoDone, SyncTodos

__all__ = [
    "MAX_TITLE_LENGTH",
    "AddTodo",
    "DeleteTodo",
    "InvalidTitle",
    "NotFound",
    "ObserveTodos",
    "RenameTodo",
    "SetTodoDone",
    "SyncFailed",
    "SyncTodos",
    "Todo",
    "TodoError",
    "TodoRepository",
    "normalize_title",
]
