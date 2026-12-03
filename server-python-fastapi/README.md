# server-python-fastapi

The to-do sync server of this repository on Python, FastAPI, and SQLite. It implements [`spec/openapi.yaml`](../spec/openapi.yaml) by the rules in [`spec/README.md`](../spec/README.md).

## Roles

| Role | Layer | Here |
|---|---|---|
| To-do and the title rule | Domain | `Todo`, `TodoChange`, `normalize_title` in [`domain/todo.py`](src/todo_server/domain/todo.py) |
| Errors | Domain | `InvalidTitle` in [`domain/errors.py`](src/todo_server/domain/errors.py) |
| Store contract | Domain | `TodoStore` in [`domain/store.py`](src/todo_server/domain/store.py) |
| Use cases | Domain | `AcceptChanges`, `GetChanges` in [`domain/use_cases.py`](src/todo_server/domain/use_cases.py) |
| Store on SQLite | Data | `SqliteTodoStore` in [`data/sqlite_store.py`](src/todo_server/data/sqlite_store.py) |
| HTTP routes, API models, mapper | Web | `build_app` in [`web/api.py`](src/todo_server/web/api.py) |
| Composition root | App | `AppContainer` in [`container.py`](src/todo_server/container.py) |

The domain imports no framework; the web and data layers import the domain but not each other; only `container.py` knows the concrete classes. [import-linter](https://github.com/seddonym/import-linter) checks this (`mise run layers`, contracts in `pyproject.toml`), so code that breaks the rule fails CI.

The web layer takes only the forms that [`spec/README.md`](../spec/README.md#server) gives. Python's own parsers take more (`UUID()` also reads `{…}`, `datetime.fromisoformat()` also reads `2026-12-03 10:15Z`, `int()` also reads `1_0`), so [`web/api.py`](src/todo_server/web/api.py) checks ids, times and `since` by pattern before it parses them.

## Run

Needs [mise](https://mise.jdx.dev/). The first time, run `mise trust` in this folder.

```sh
mise run serve
```

The server listens on http://127.0.0.1:8000 (the API docs are at `/docs`) and keeps the list in `todo.db` in this folder. `TODO_DB` and `PORT` change them.

## Tests

| Task | What it runs |
|---|---|
| `mise run test` | The title rule, and the server scenarios S1–S11 through the routes on a fresh database |
| `mise run layers` | The dependency rule between the layers |
| `mise run api-test` | Starts the server on an empty database and runs [`spec/api-tests`](../spec/api-tests), the same HTTP tests every server in this repository runs |
| `mise run ci` | All three, as CI does |
