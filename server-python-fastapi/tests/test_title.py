"""The title rule in the domain, with no web or database around it."""

import pytest

from todo_server.domain import InvalidTitle, normalize_title


def test_trims_spaces_and_newlines() -> None:
    assert normalize_title("  Buy milk\n") == "Buy milk"


@pytest.mark.parametrize("title", ["", "   ", "\n\t "])
def test_rejects_a_blank_title(title: str) -> None:
    with pytest.raises(InvalidTitle):
        normalize_title(title)


@pytest.mark.parametrize("letter", ["가", "😀"])
def test_counts_code_points(letter: str) -> None:
    assert normalize_title(letter * 200) == letter * 200
    with pytest.raises(InvalidTitle):
        normalize_title(letter * 201)


@pytest.mark.parametrize("space", ["\u0085", "\u00a0", "\u3000"], ids=["U+0085", "U+00A0", "U+3000"])
def test_trims_unicode_whitespace(space: str) -> None:
    assert normalize_title(f"{space}Tea{space}") == "Tea"


@pytest.mark.parametrize("other", ["\u001f", "\u200b"], ids=["U+001F", "U+200B"])
def test_keeps_characters_that_are_not_whitespace(other: str) -> None:
    assert normalize_title(f"{other}Tea{other}") == f"{other}Tea{other}"
