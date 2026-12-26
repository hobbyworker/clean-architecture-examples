import asyncio
import traceback
from collections.abc import Coroutine
from pathlib import Path

from gi.repository import Adw, GObject, Gtk, Pango

from todo_app.presentation import TodoListViewModel, TodoRow
from todo_app.views import names


@Gtk.Template(filename=str(Path(__file__).with_name("todo_list_window.ui")))
class TodoListWindow(Adw.ApplicationWindow):
    """The to-do list. It draws the view model's values and passes the user's clicks and keys on; it decides nothing.

    What is where is in `todo_list_window.ui`, and the words are in `names.py`.
    """

    __gtype_name__ = "TodoListWindow"

    sync_button: Gtk.Button = Gtk.Template.Child()
    spinner: Adw.Spinner = Gtk.Template.Child()
    new_title: Gtk.Entry = Gtk.Template.Child()
    add_button: Gtk.Button = Gtk.Template.Child()
    list: Gtk.ListBox = Gtk.Template.Child()
    offline: Gtk.Label = Gtk.Template.Child()

    def __init__(self, application: Adw.Application, view_model: TodoListViewModel) -> None:
        super().__init__(application=application, title=names.TITLE)
        self._view_model = view_model

        self.sync_button.set_label(names.SYNC)
        self.new_title.set_placeholder_text(names.NEW_TODO)
        _name(self.new_title, names.NEW_TODO)
        self.add_button.set_label(names.ADD)
        self.offline.set_label(names.OFFLINE)

        # The view model's values, bound to the widgets that show them.
        show = GObject.BindingFlags.SYNC_CREATE
        view_model.bind_property("new-title", self.new_title, "text", show | GObject.BindingFlags.BIDIRECTIONAL)
        view_model.bind_property("is-syncing", self.spinner, "visible", show)
        view_model.bind_property("is-offline", self.offline, "visible", show)
        view_model.connect("notify::problem", self._on_problem)
        self.list.bind_model(view_model.rows, self._make_row)

        # The user's clicks and keys, passed on.
        self.sync_button.connect("clicked", lambda _: self._start(view_model.sync()))
        self.add_button.connect("clicked", lambda _: self._start(view_model.add()))
        self.new_title.connect("activate", lambda _: self._start(view_model.add()))
        self.connect("notify::is-active", self._on_active)

        # The rows follow the list for as long as the window is open.
        self._running = self._start(view_model.run())
        self.connect("close-request", self._on_close)

    def _start(self, work: Coroutine[object, object, None]) -> asyncio.Task[None]:
        """Runs the view model's work on the window's main loop. The app does not quit before the work is done, so a
        change made just before the window closes is still saved."""
        application = self.get_application()
        task = application.create_asyncio_task(work)
        task.add_done_callback(lambda task: _stop_if_failed(application, task))
        return task

    def _on_active(self, *_: object) -> None:
        # Coming to the front is when the list may be behind the other devices.
        if self.is_active():
            self._start(self._view_model.sync())

    def _on_close(self, *_: object) -> bool:
        self._running.cancel()
        return False  # and let the window close

    def _make_row(self, row: TodoRow) -> Gtk.Widget:
        # A circle that fills when the to-do is done, named for what pressing it does.
        done = Gtk.Button(
            icon_name="radio-checked-symbolic" if row.is_done else "radio-symbolic",
            valign=Gtk.Align.CENTER,
            css_classes=["flat", "circular"],
        )
        _name(done, names.MARK_NOT_DONE if row.is_done else names.MARK_DONE)
        done.connect("clicked", lambda _: self._start(self._view_model.toggle_done(row)))

        title = Gtk.Label(label=row.title, xalign=0, hexpand=True, ellipsize=Pango.EllipsizeMode.END)
        if row.is_done:
            struck_through = Pango.AttrList()
            struck_through.insert(Pango.attr_strikethrough_new(True))
            title.set_attributes(struck_through)
            title.add_css_class("dim-label")

        rename = Gtk.Button(label=names.RENAME, valign=Gtk.Align.CENTER, css_classes=["flat"])
        rename.connect("clicked", lambda _: self._rename(row))
        delete = Gtk.Button(label=names.DELETE, valign=Gtk.Align.CENTER, css_classes=["flat"])
        delete.connect("clicked", lambda _: self._start(self._view_model.delete(row.id)))

        box = Gtk.Box(spacing=6, margin_start=6, margin_end=6, margin_top=6, margin_bottom=6)
        for widget in (done, title, rename, delete):
            box.append(widget)
        # A row reads as its title to a screen reader.
        item = Gtk.ListBoxRow(child=box, activatable=False)
        _name(item, row.title)
        return item

    def _rename(self, row: TodoRow) -> None:
        title = Gtk.Entry(text=row.title, activates_default=True)
        _name(title, names.NEW_TODO)
        dialog = Adw.AlertDialog(heading=names.RENAME, extra_child=title, default_response="save", focus_widget=title)
        dialog.add_response("cancel", names.CANCEL)
        dialog.add_response("save", names.SAVE)
        dialog.set_response_appearance("save", Adw.ResponseAppearance.SUGGESTED)
        dialog.connect(
            "response::save", lambda *_: self._start(self._view_model.rename(row.id, title.get_text()))
        )
        dialog.present(self)

    def _on_problem(self, *_: object) -> None:
        problem = self._view_model.problem
        if problem is None:
            return
        dialog = Adw.AlertDialog(body=names.PROBLEMS[problem])
        dialog.add_response("ok", names.OK)
        dialog.connect("response", lambda *_: self._view_model.dismiss_problem())
        dialog.present(self)


def _stop_if_failed(application: Adw.Application, task: asyncio.Task[None]) -> None:
    """The view model handles every error the app knows. Any other, such as a database that fails, stops the app: going
    on would hide it."""
    if not task.cancelled() and (error := task.exception()):
        traceback.print_exception(error)
        application.quit()


def _name(widget: Gtk.Accessible, name: str) -> None:
    """What a screen reader calls the widget."""
    widget.update_property([Gtk.AccessibleProperty.LABEL], [name])
