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


@dataclass(frozen=True, slots=True)
class Todo:
    """A to-do (spec/README.md). A plain value: it knows nothing about the window, the database, or the server."""

    id: UUID
    title: str
    is_done: bool
    updated_at: datetime
    """Set each time the user changes the to-do. Orders the list; conflicts are decided by the server instead."""
    deleted: bool
    """Deleting marks the to-do instead of removing it, so the deletion can reach the other devices."""


def normalize_title(title: str) -> str:
    """The title rule: leading and trailing whitespace (newlines too) removed, then 1–200 Unicode code points.

    `len()` counts code points, which is what the rule asks. A Python string can hold half of a surrogate pair, which
    is no character: such a title is refused here rather than by the server, where a change it never accepts would
    block every later push.
    """
    trimmed = title.strip(WHITESPACE)
    if not 1 <= len(trimmed) <= MAX_TITLE_LENGTH:
        raise InvalidTitle("A title has 1 to 200 characters.")
    if any("\ud800" <= character <= "\udfff" for character in trimmed):
        raise InvalidTitle("A title is Unicode text, without half a surrogate pair.")
    return trimmed
