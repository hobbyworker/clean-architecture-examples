from collections.abc import Sequence
from typing import Protocol

from .todo import Changes, TodoChange


class TodoStore(Protocol):
    """What the use cases need from storage. The data layer implements it; the domain never knows how."""

    def apply(self, changes: Sequence[TodoChange]) -> Changes:
        """Give each change the next revision, in order, and let it replace the to-do with the same id.

        All of them or none, and other requests cannot take the same revisions. Returns the stored to-dos and
        the latest revision after them.
        """
        ...

    def changes_since(self, revision: int) -> Changes:
        """Every to-do with a revision greater than `revision`, ordered by revision, deleted ones included,
        and the latest revision, read at the same moment."""
        ...
