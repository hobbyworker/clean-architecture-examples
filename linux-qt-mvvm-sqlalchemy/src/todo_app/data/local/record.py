from uuid import UUID

from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column


class Record(DeclarativeBase):
    """What the database's tables are made from. The database has one version, so they are made when it is opened,
    rather than by migrations."""


class TodoRecord(Record):
    """A row of the `todos` table: the database model of a to-do. It never leaves the data layer: the mapper turns it
    into a domain `Todo`."""

    __tablename__ = "todos"

    id: Mapped[UUID] = mapped_column(primary_key=True)
    title: Mapped[str]
    is_done: Mapped[bool]
    updated_at: Mapped[int]
    """Milliseconds since 1970, UTC: SQLite has no date type, and the API's times have milliseconds too."""
    deleted: Mapped[bool]
    pending: Mapped[bool]


class SyncStateRecord(Record):
    """The one row that holds the sync cursor."""

    __tablename__ = "sync_state"

    THE_ONLY = 1

    id: Mapped[int] = mapped_column(primary_key=True, default=THE_ONLY)
    cursor: Mapped[int]
