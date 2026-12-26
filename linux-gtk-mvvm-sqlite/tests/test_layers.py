"""What import-linter cannot see: every part of GLib and GTK is imported from one package, `gi.repository`, and a clock
or a new id is one call away in the standard library."""

import ast
from pathlib import Path

import pytest

SOURCE = Path(__file__).parent.parent / "src" / "todo_app"


def modules(layer: str) -> list[Path]:
    return sorted((SOURCE / layer).rglob("*.py"))


def test_the_presentation_uses_gobject_and_no_gtk():
    used = {
        name.name
        for module in modules("presentation")
        for node in ast.walk(ast.parse(module.read_text()))
        if isinstance(node, ast.ImportFrom) and node.module == "gi.repository"
        for name in node.names
    }
    assert used == {"Gio", "GObject"}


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
