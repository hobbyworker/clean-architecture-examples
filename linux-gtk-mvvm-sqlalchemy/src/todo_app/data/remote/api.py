"""The API models of spec/openapi.yaml, field for field. Only the mapper turns them into domain values."""

from typing import NotRequired, TypedDict


class TodoDTO(TypedDict):
    id: str
    title: str
    isDone: bool
    updatedAt: str
    deleted: bool
    revision: NotRequired[int]
    """Given by the server. An app does not send it."""


class PushDTO(TypedDict):
    changes: list[TodoDTO]


class ChangesDTO(TypedDict):
    changes: list[TodoDTO]
    latestRevision: int
