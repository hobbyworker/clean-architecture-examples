from dataclasses import dataclass
from datetime import datetime
from uuid import UUID

from .errors import InvalidTitle

MAX_TITLE_LENGTH = 200

# The whitespace of the title rule: the 25 characters with the Unicode White_Space property.
# str.strip() with no argument would also remove U+001C–U+001F.
WHITESPACE = (
    "\t\n\v\f\r \x85\xa0\u1680"
    "\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007\u2008\u2009\u200a"
    "\u2028\u2029\u202f\u205f\u3000"
)


def normalize_title(title: str) -> str:
    """The title rule: leading and trailing whitespace (newlines too) removed, then 1–200 Unicode code points.

    `len()` counts code points, which is what the rule asks.
    """
    trimmed = title.strip(WHITESPACE)
    if not trimmed:
        raise InvalidTitle("The title is empty.")
    if len(trimmed) > MAX_TITLE_LENGTH:
        raise InvalidTitle(f"The title is longer than {MAX_TITLE_LENGTH} characters.")
    return trimmed


@dataclass(frozen=True, slots=True)
class TodoChange:
    """A to-do as an app sends it."""

    id: UUID
    title: str
    is_done: bool
    updated_at: datetime
    deleted: bool


@dataclass(frozen=True, slots=True)
class Todo:
    """A to-do as the server keeps it: the change plus the revision the server gave it (higher = received later)."""

    id: UUID
    title: str
    is_done: bool
    updated_at: datetime
    deleted: bool
    revision: int


@dataclass(frozen=True, slots=True)
class Changes:
    """To-dos and the latest revision on the server, read together so an app never skips a change."""

    todos: list[Todo]
    latest_revision: int
