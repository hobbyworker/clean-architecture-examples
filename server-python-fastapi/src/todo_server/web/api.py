"""The routes of spec/openapi.yaml. API models live here, and the mapper turns them into domain objects and back,
so the domain never sees a JSON field name and the API never sees a dataclass."""

import re
from datetime import UTC, datetime, timedelta, timezone
from typing import Annotated, Literal
from uuid import UUID

from fastapi import Depends, FastAPI, Request, Response
from fastapi.exception_handlers import http_exception_handler
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import AfterValidator, BaseModel, BeforeValidator, ConfigDict, Field, StrictBool, StrictStr
from starlette.exceptions import HTTPException

from todo_server.domain import AcceptChanges, Changes, GetChanges, InvalidTitle, TodoChange

# The forms of spec/README.md and no others. Python's own parsers take more: UUID() also reads {…}, urn:uuid:… and
# 32 digits, datetime.fromisoformat() also reads 2026-12-03 10:15Z or +0900, and int() also reads 1_0 or " 1".
_UUID = re.compile(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
_DATE_TIME = re.compile(
    r"([0-9]{4})-([0-9]{2})-([0-9]{2})[Tt]([0-9]{2}):([0-9]{2}):([0-9]{2})"
    r"(?:\.([0-9]+))?(?:Z|([+-])([0-9]{2}):([0-9]{2}))"
)
_DIGITS = re.compile(r"[0-9]+")
_SURROGATE = re.compile(r"[\ud800-\udfff]")
_MAX_REVISION = 2**63 - 1  # the largest integer SQLite holds


def _uuid(value: object) -> UUID:
    """`id`: 8-4-4-4-12 hexadecimal digits in either case. The UUID keeps it in lowercase."""
    if isinstance(value, str) and _UUID.fullmatch(value):
        return UUID(value)
    raise ValueError("id must be 8-4-4-4-12 hexadecimal digits")


def _unicode_text(value: str) -> str:
    """`title`: no unpaired surrogate. JSON can carry one as an escape such as \\ud800, but it is no character."""
    if _SURROGATE.search(value):
        raise ValueError("title must be valid Unicode text")
    return value


def _time(value: object) -> datetime:
    """`updatedAt`: an RFC 3339 date-time with a time zone, in the years 1–9999 as written and in UTC.

    Digits after the milliseconds are dropped, as the API keeps milliseconds.
    """
    match = _DATE_TIME.fullmatch(value) if isinstance(value, str) else None
    if match is None or int(match[9] or 0) > 23 or int(match[10] or 0) > 59:
        raise ValueError("updatedAt must be a date-time with a time zone, such as 2026-12-03T10:15:30.123Z")
    year, month, day, hour, minute, second = (int(part) for part in match.group(1, 2, 3, 4, 5, 6))
    millis = int((match[7] or "").ljust(3, "0")[:3])
    offset = timedelta(hours=int(match[9] or 0), minutes=int(match[10] or 0))
    # datetime() refuses a date or time that does not exist: February 30, 24:00, 23:59:60, the year 0.
    written = datetime(
        year, month, day, hour, minute, second, millis * 1000, tzinfo=timezone(-offset if match[8] == "-" else offset)
    )
    try:
        return written.astimezone(UTC)
    except OverflowError:
        raise ValueError("updatedAt must be in the years 1-9999 in UTC") from None


def _since(request: Request) -> int:
    """`since`: absent means 0; otherwise given once, in decimal digits, at most the largest revision."""
    values = request.query_params.getlist("since")
    if not values:
        return 0
    # Leading zeros go first: int() refuses more than 4300 digits, zeros included.
    digits = values[0].lstrip("0") or "0"
    if len(values) == 1 and _DIGITS.fullmatch(values[0]) and len(digits) <= 19 and int(digits) <= _MAX_REVISION:
        return int(digits)
    raise RequestValidationError(
        [{"type": "value_error", "loc": ("query", "since"), "msg": "since must be an integer from 0 to 2**63 - 1"}]
    )


class TodoChangeModel(BaseModel):
    """A to-do as an app sends it (TodoChange in openapi.yaml)."""

    model_config = ConfigDict(extra="forbid")

    id: Annotated[UUID, BeforeValidator(_uuid)]
    title: Annotated[StrictStr, AfterValidator(_unicode_text)]
    isDone: StrictBool
    updatedAt: Annotated[datetime, BeforeValidator(_time)]
    deleted: StrictBool


class PushModel(BaseModel):
    model_config = ConfigDict(extra="forbid")

    changes: list[TodoChangeModel] = Field(min_length=1, max_length=500)


class TodoModel(BaseModel):
    id: str
    title: str
    isDone: bool
    updatedAt: str
    deleted: bool
    revision: int


class ChangesModel(BaseModel):
    changes: list[TodoModel]
    latestRevision: int


class HealthModel(BaseModel):
    status: Literal["ok"] = "ok"


def _to_domain(model: TodoChangeModel) -> TodoChange:
    return TodoChange(
        id=model.id, title=model.title, is_done=model.isDone, updated_at=model.updatedAt, deleted=model.deleted
    )


def _to_api(changes: Changes) -> ChangesModel:
    return ChangesModel(
        changes=[
            TodoModel(
                id=str(todo.id),
                title=todo.title,
                isDone=todo.is_done,
                updatedAt=todo.updated_at.astimezone(UTC).isoformat(timespec="milliseconds").replace("+00:00", "Z"),
                deleted=todo.deleted,
                revision=todo.revision,
            )
            for todo in changes.todos
        ],
        latestRevision=changes.latest_revision,
    )


def _error(code: str, message: str) -> JSONResponse:
    return JSONResponse(status_code=400, content={"error": {"code": code, "message": message}})


def build_app(accept_changes: AcceptChanges, get_changes: GetChanges) -> FastAPI:
    """The HTTP routes, given the use cases they call. The composition root decides which store is behind them."""
    app = FastAPI(title="To-do sync API", version="1.0.0")

    @app.exception_handler(RequestValidationError)
    async def invalid_request(_: Request, exc: RequestValidationError) -> JSONResponse:
        first = exc.errors()[0] if exc.errors() else {}
        where = ".".join(str(part) for part in first.get("loc", ()))
        return _error("invalid_request", f"{where}: {first.get('msg', 'invalid request')}")

    @app.exception_handler(HTTPException)
    async def unreadable_body(request: Request, exc: HTTPException) -> Response:
        # FastAPI answers 400 for a body it cannot read, such as bytes that are not UTF-8. Any other HTTP error,
        # such as 404 for a path that does not exist, keeps FastAPI's own answer.
        if exc.status_code == 400:
            return _error("invalid_request", f"body: {exc.detail}")
        return await http_exception_handler(request, exc)

    @app.exception_handler(InvalidTitle)
    async def invalid_title(_: Request, exc: InvalidTitle) -> JSONResponse:
        return _error("invalid_title", str(exc))

    @app.get("/health")
    def health() -> HealthModel:
        return HealthModel()

    @app.get("/todos/changes")
    def changes(since: Annotated[int, Depends(_since)]) -> ChangesModel:
        return _to_api(get_changes(since))

    @app.post("/todos/changes")
    def push(body: PushModel) -> ChangesModel:
        return _to_api(accept_changes([_to_domain(change) for change in body.changes]))

    return app
