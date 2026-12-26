"""What import-linter cannot see: it takes Qt for one package, `PySide6`, whichever part is imported, and a clock or a new
id is one call away in the standard library."""

import ast
from pathlib import Path

import pytest

SOURCE = Path(__file__).parent.parent / "src" / "todo_app"


def modules(layer: str) -> list[Path]:
    return sorted((SOURCE / layer).rglob("*.py"))


def test_the_presentation_uses_qtcore_and_nothing_that_draws():
    used = {
        node.module
        for module in modules("presentation")
        for node in ast.walk(ast.parse(module.read_text()))
        if isinstance(node, ast.ImportFrom) and node.module.startswith("PySide6")
    }
    assert used == {"PySide6.QtCore"}


@pytest.mark.parametrize("layer", ["domain", "presentation"])
def test_the_inner_layers_read_no_clock_and_make_no_ids(layer: str):
    calls = {
        ast.unparse(node.func)
        for module in modules(layer)
        for node in ast.walk(ast.parse(module.read_text()))
        if isinstance(node, ast.Call)
    }
    hidden_inputs = {"datetime.now", "datetime.utcnow", "datetime.today", "time", "time.time", "uuid4", "uuid.uuid4"}
    assert not calls & hidden_inputs
