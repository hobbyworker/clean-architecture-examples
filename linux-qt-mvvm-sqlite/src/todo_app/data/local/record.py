from dataclasses import dataclass


@dataclass(frozen=True, slots=True)
class TodoRecord:
    """A row of the `todos` table: the database model of a to-do. It never leaves the data layer: the mapper turns it
    into a domain `Todo`."""

    id: str
    """The id as lowercase text, as the API writes it."""
    title: str
    is_done: int
    updated_at: int
    """Milliseconds since 1970, UTC: SQLite has no date type, and the API's times have milliseconds too."""
    deleted: int
