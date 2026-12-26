"""The title rule, and the use cases against an in-memory repository. The test fixes the clock and the new ids."""

from datetime import UTC, datetime, timedelta
from uuid import uuid4

import pytest

from fakes import FakeClock, FakeTodoRepository
from todo_app.domain import AddTodo, DeleteTodo, InvalidTitle, NotFound, RenameTodo, SetTodoDone, Todo, normalize_title

EPOCH = datetime(1970, 1, 1, tzinfo=UTC)

# Unicode's White_Space property: the 25 characters every sample trims.
WHITE_SPACE = (
    "\u0009\u000a\u000b\u000c\u000d\u0020\u0085\u00a0\u1680\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007"
    "\u2008\u2009\u200a\u2028\u2029\u202f\u205f\u3000"
)


def test_trims_spaces_and_newlines():
    assert normalize_title("  Buy milk\n") == "Buy milk"


def test_trims_exactly_unicode_white_space():
    # Every character there is, but for half pairs: only those 25 are trimmed.
    codes = (code for code in range(0x110000) if not 0xD800 <= code <= 0xDFFF)
    assert "".join(chr(code) for code in codes if normalize_title(chr(code) + "a") == "a") == WHITE_SPACE


@pytest.mark.parametrize("title", ["\x1fa", "\u200ba"])
def test_keeps_what_is_not_white_space(title: str):
    assert normalize_title(title) == title


@pytest.mark.parametrize("title", ["", "   ", "\n\t ", WHITE_SPACE])
def test_rejects_a_blank_title(title: str):
    with pytest.raises(InvalidTitle):
        normalize_title(title)


@pytest.mark.parametrize("title", ["a\ud800", "\udc00a", "a\udc00\ud800b"], ids=["high", "low", "swapped"])
def test_rejects_an_unpaired_surrogate(title: str):
    with pytest.raises(InvalidTitle):
        normalize_title(title)


@pytest.mark.parametrize("letter", ["가", "😀"])
def test_counts_code_points(letter: str):
    assert normalize_title(letter * 200) == letter * 200
    with pytest.raises(InvalidTitle):
        normalize_title(letter * 201)


async def test_add_saves_the_trimmed_title_with_the_given_id_and_time():
    repository, id = FakeTodoRepository(), uuid4()
    todo = await AddTodo(repository, FakeClock(EPOCH), lambda: id)("  Buy milk ")
    assert todo == Todo(id, "Buy milk", False, EPOCH + timedelta(seconds=1), False)
    assert repository.todos == {id: todo}


async def test_add_with_a_blank_title_saves_nothing():
    repository = FakeTodoRepository()
    with pytest.raises(InvalidTitle):
        await AddTodo(repository, FakeClock(), uuid4)("  ")
    assert not repository.todos


async def test_each_change_moves_updated_at_forward():
    repository, clock = FakeTodoRepository(), FakeClock(EPOCH)
    todo = await AddTodo(repository, clock, uuid4)("Buy milk")
    await RenameTodo(repository, clock)(todo.id, "Buy oat milk")
    await SetTodoDone(repository, clock)(todo.id, True)
    await DeleteTodo(repository, clock)(todo.id)
    assert repository.todos[todo.id] == Todo(todo.id, "Buy oat milk", True, EPOCH + timedelta(seconds=4), True)


async def test_a_missing_or_deleted_todo_is_not_found():
    repository, clock = FakeTodoRepository(), FakeClock()
    rename = RenameTodo(repository, clock)
    with pytest.raises(NotFound):
        await rename(uuid4(), "Anything")
    todo = await AddTodo(repository, clock, uuid4)("Buy milk")
    await DeleteTodo(repository, clock)(todo.id)
    with pytest.raises(NotFound):
        await rename(todo.id, "Anything")


async def test_rename_checks_the_title_first():
    repository, clock = FakeTodoRepository(), FakeClock()
    todo = await AddTodo(repository, clock, uuid4)("Buy milk")
    with pytest.raises(InvalidTitle):
        await RenameTodo(repository, clock)(todo.id, "\n")
    assert repository.todos[todo.id].title == "Buy milk"
