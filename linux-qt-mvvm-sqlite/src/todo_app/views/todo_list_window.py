import asyncio
from pathlib import Path
from uuid import UUID

from PySide6.QtCore import QObject, Slot
from PySide6.QtQml import QQmlApplicationEngine

from todo_app.presentation import TodoListViewModel


class TodoListWindow(QObject):
    """The to-do list. `TodoListWindow.qml` draws the view model's values, bound to them, and passes the user's clicks
    and keys here, where each starts the view model's work; neither decides anything.

    What is where is in the QML file, and the words are in `Names.qml`.
    """

    def __init__(self, view_model: TodoListViewModel) -> None:
        super().__init__()
        self._view_model = view_model
        self._closed = asyncio.Event()

    async def run(self) -> None:
        """Opens the window, and keeps its rows following the list until it is closed.

        The group holds all the work the window starts. It waits for that work before it ends, so a change made just
        before the window closes is still saved. The view model handles every error the app knows; any other, such as
        a database that fails, ends the group and with it the app: going on would hide it.
        """
        async with asyncio.TaskGroup() as self._work:
            engine = QQmlApplicationEngine()
            engine.setInitialProperties({"viewModel": self._view_model, "actions": self})
            engine.load(Path(__file__).with_name("TodoListWindow.qml"))
            if not engine.rootObjects():
                raise RuntimeError("TodoListWindow.qml did not load; Qt has said why.")
            following = self._work.create_task(self._view_model.run())
            await self._closed.wait()
            following.cancel()

    def closed(self) -> None:
        self._closed.set()

    @Slot()
    def add(self) -> None:
        self._work.create_task(self._view_model.add())

    @Slot(str, str)
    def rename(self, id: str, title: str) -> None:
        self._work.create_task(self._view_model.rename(UUID(id), title))

    @Slot(str, bool)
    def toggleDone(self, id: str, is_done: bool) -> None:
        self._work.create_task(self._view_model.toggle_done(UUID(id), is_done))

    @Slot(str)
    def delete(self, id: str) -> None:
        self._work.create_task(self._view_model.delete(UUID(id)))

    @Slot()
    def sync(self) -> None:
        self._work.create_task(self._view_model.sync())

    @Slot()
    def dismissProblem(self) -> None:
        self._view_model.dismiss_problem()
