# linux-qt-mvvm-sqlalchemy

The to-do app of this repository for Linux: Qt Quick with MVVM, SQLAlchemy on SQLite on the device, all in Python, and any server in this repository. It follows [`spec/`](../spec).

## Roles

| Role | Here | Where |
|---|---|---|
| To-do entity | `Todo` | [`domain/todo.py`](src/todo_app/domain/todo.py) |
| Errors | `TodoError`: `InvalidTitle`, `NotFound`, `SyncFailed` | [`domain/errors.py`](src/todo_app/domain/errors.py) |
| Title rule | `normalize_title` | [`domain/todo.py`](src/todo_app/domain/todo.py) |
| Repository contract | `TodoRepository` | [`domain/repository.py`](src/todo_app/domain/repository.py) |
| Use cases | `ObserveTodos`, `AddTodo`, `RenameTodo`, `SetTodoDone`, `DeleteTodo`, `SyncTodos` | [`domain/use_cases.py`](src/todo_app/domain/use_cases.py) |
| Local data source | `SqlAlchemyTodoLocalDataSource`, with the database model `TodoRecord` | [`data/local/`](src/todo_app/data/local) |
| Remote data source | `HttpTodoRemoteDataSource`, with the API models `TodoDTO` | [`data/remote/`](src/todo_app/data/remote) |
| Repository | `OfflineFirstTodoRepository` | [`data/offline_first_todo_repository.py`](src/todo_app/data/offline_first_todo_repository.py) |
| Mappers | `record_to_todo`, `write_todo`, `todo_to_dto`, `dto_to_changes` | [`data/mapper.py`](src/todo_app/data/mapper.py) |
| Screen state | `TodoListViewModel`, with its rows `TodoRow` in `TodoRows` and problems `TodoProblem` | [`presentation/todo_list_view_model.py`](src/todo_app/presentation/todo_list_view_model.py) |
| Screen | `TodoListWindow`, with its layout in `TodoListWindow.qml` and its words in `Names.qml` | [`views/`](src/todo_app/views) |
| Composition root | `AppContainer` | [`container.py`](src/todo_app/container.py) |

## Layers

Python has no modules a compiler keeps apart, so [import-linter](https://import-linter.readthedocs.io) checks the rule, from the contracts in [`pyproject.toml`](pyproject.toml). `domain` imports nothing of the app, and no Qt, database or network; `data` and `presentation` import only `domain`, and not each other; `views` imports only `presentation`; only `container.py` names all of them. import-linter takes Qt for one package, `PySide6`, whichever part is imported, so [`tests/test_layers.py`](tests/test_layers.py) checks the rest: the presentation takes only `QtCore` from it, and neither inner layer reads the clock or makes an id.

Things worth noticing in this stack:

- **One loop runs everything.** [qasync](https://github.com/CabbageDevelopment/qasync) runs asyncio on Qt's event loop. Every `await` in the view model comes back on the window's thread, so every property changes there, and no signal carries a result from one thread to another. The database and the network work on other threads and hand back only values. The tests, which have no window, run the same code on asyncio's own loop. PySide6 has a loop of its own for this, `QtAsyncio`, but it still works through asyncio's event loop policies, which Python 3.16 is to remove.
- **The view model is a QObject, but draws nothing.** Its properties tell the window when they change, and the QML binds to them by name; its rows are a `QAbstractListModel`, which the `ListView` draws. Both come from QtCore, so the presentation needs no display. What QML reads is named as Qt names things (`newTitle`, `isOffline`); the rest is named as Python does.
- **The window is two files.** `TodoListWindow.qml` draws and binds; QML cannot await, so its clicks go to the slots of `TodoListWindow` in Python, each of which starts one piece of the view model's work. Neither decides anything.
- **The clock and the ids come from outside.** The use cases take functions, `now` and `new_id`. The app passes the system clock and `uuid4`; the tests pass a clock that moves one second forward on every reading.
- **Records stay inside the data layer.** Every operation gets a session of its own, one operation at a time, on one thread of the database's own, since SQLite answers synchronously, and only `Todo` values leave. That matters more here than with plain rows: a `TodoRecord` belongs to its session. After a commit its values are read from the database again, and once the session has ended, reading them fails. `updated_at` is stored as Unix milliseconds, since SQLite has no date type; the mapper translates. The database has one version, so `create_all` makes it rather than migrations.
- **The answers are checked by hand.** `dto_to_changes` matches the JSON against the shape and types of the API, so an answer with a missing field is a sync failure, not a to-do without a title.
- **Closing the window does not lose the last change.** The app ends when `TodoListWindow.run` does, which waits for the work the window has started, not when the last window closes.
- **Only the spec's errors are caught.** The inner layers raise `TodoError` and catch nothing else; the remote data source turns every HTTP and JSON failure into `SyncFailed` before it leaves. A local database that fails is not one of them, so the app stops, as it does when it cannot open the database.
- **Sync failures are a state, not an error.** When the server cannot be reached, the window says so quietly and the changes wait on the device; only problems with something the user did show a dialog.

## Run

Needs Linux with a desktop, and [mise](https://mise.jdx.dev), which installs Python 3.15 and uv. Qt comes with PySide6, from `uv.lock`; the system's own is not used. It was tried on Fedora 45, on GNOME.

1. Start a server, for example [`server-python-fastapi`](../server-python-fastapi) (`mise run serve`, port 8000).
2. Start the app:

   ```bash
   mise run start
   ```

The app talks to `http://127.0.0.1:8000`. To use another server, set the environment variable `TODO_SERVER_URL` before starting it. It keeps its database in `~/.local/share/com.example.TodoQtSqlalchemy/Todo.db`.

## Tests

```bash
mise run test
mise run layers
```

| Tests | What they check |
|---|---|
| [`test_domain.py`](tests/test_domain.py) | The title rule (exactly the 25 white space characters trimmed, code points counted, half a surrogate pair refused) and the use cases, with a fixed clock |
| [`test_scenarios.py`](tests/test_scenarios.py) | The app scenarios A1–A12 of [`spec/scenarios.md`](../spec/scenarios.md), with two devices and an in-memory server; a sync asked for while one runs joins it |
| [`test_remote.py`](tests/test_remote.py) | The HTTP requests and the JSON the app sends and accepts |
| [`test_presentation.py`](tests/test_presentation.py) | The screen state: rows, problems, the offline state, and a sync after every change |
| [`test_layers.py`](tests/test_layers.py) | The part of the dependency rule import-linter cannot see |
| [`test_live_server.py`](tests/test_live_server.py) | Two devices meeting on a real server. Runs only with `TODO_SERVER_URL` set: `TODO_SERVER_URL=http://127.0.0.1:8000 mise run test` |

They need no display. The window itself is only checked by opening the app.
