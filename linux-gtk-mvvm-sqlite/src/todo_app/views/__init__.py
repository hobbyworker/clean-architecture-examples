"""The window. It knows the presentation layer and GTK, and nothing of the domain or the data."""

import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")

from .todo_list_window import TodoListWindow  # noqa: E402

__all__ = ["TodoListWindow"]
