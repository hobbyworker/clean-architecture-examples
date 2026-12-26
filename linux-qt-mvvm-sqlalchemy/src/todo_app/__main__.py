"""The app as Qt runs it (`python3 -m todo_app`). At launch it asks the composition root for the screen state, once,
and opens the window with it; it knows nothing else of the app."""

import sys

from PySide6.QtGui import QGuiApplication
from qasync import QEventLoop

from todo_app.container import AppContainer
from todo_app.views import TodoListWindow

APP_ID = "com.example.TodoQtSqlalchemy"


def main() -> None:
    app = QGuiApplication(sys.argv)
    # The app ends when the window's work is done, not the moment the window closes.
    app.setQuitOnLastWindowClosed(False)
    # asyncio runs on Qt's event loop, so the app has one loop and one thread for its window.
    with QEventLoop(app) as loop:
        window = TodoListWindow(AppContainer.live(APP_ID).todo_list_view_model)
        app.lastWindowClosed.connect(window.closed)
        loop.run_until_complete(window.run())


if __name__ == "__main__":
    main()
