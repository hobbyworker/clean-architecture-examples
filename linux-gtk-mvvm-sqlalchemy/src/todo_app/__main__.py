"""The app as GTK runs it (`python3 -m todo_app`). At launch it asks the composition root for the screen state, once,
and opens the window with it; it knows nothing else of the app."""

import sys
from contextlib import closing

from todo_app.views import TodoListWindow  # first: it says which versions of GTK and Adwaita the app uses

from gi.events import GLibEventLoop  # isort: skip
from gi.repository import Adw  # isort: skip

from todo_app.container import AppContainer  # isort: skip

APP_ID = "com.example.TodoGtkSqlalchemy"


class TodoApp(Adw.Application):
    def __init__(self) -> None:
        super().__init__(application_id=APP_ID)

    def do_activate(self) -> None:
        # Opening the app again brings the one window to the front.
        window = self.get_active_window() or TodoListWindow(self, AppContainer.live(APP_ID).todo_list_view_model)
        window.present()


def main() -> int:
    # asyncio runs on GLib's main loop, the one GTK runs on, so the app has one loop and one thread for its window.
    with closing(GLibEventLoop()) as loop, loop:
        return TodoApp().run(sys.argv)


if __name__ == "__main__":
    sys.exit(main())
