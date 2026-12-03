# windows-wpf-mvvm-sqlite

The to-do app of this repository for Windows: WPF with MVVM, SQLite on the device with hand-written SQL, and any server in this repository. It follows [`spec/`](../spec).

## Roles

| Role | Here | Where |
|---|---|---|
| To-do entity | `Todo` | [`TodoApp.Domain/Entities/Todo.cs`](src/TodoApp.Domain/Entities/Todo.cs) |
| Errors | `TodoError`, thrown as `TodoException` | [`TodoApp.Domain/Entities/TodoError.cs`](src/TodoApp.Domain/Entities/TodoError.cs) |
| Title rule | `TodoTitle` | [`TodoApp.Domain/Entities/TodoTitle.cs`](src/TodoApp.Domain/Entities/TodoTitle.cs) |
| Repository contract | `ITodoRepository` | [`TodoApp.Domain/Repositories/ITodoRepository.cs`](src/TodoApp.Domain/Repositories/ITodoRepository.cs) |
| Use cases | `ObserveTodos`, `AddTodo`, `RenameTodo`, `SetTodoDone`, `DeleteTodo`, `SyncTodos` | [`TodoApp.Domain/UseCases/TodoUseCases.cs`](src/TodoApp.Domain/UseCases/TodoUseCases.cs) |
| Local data source | `SqliteTodoLocalDataSource`, with the database model `TodoRecord` | [`TodoApp.Data/Local/`](src/TodoApp.Data/Local) |
| Remote data source | `HttpClientTodoRemoteDataSource`, with the API models `TodoDto` | [`TodoApp.Data/Remote/`](src/TodoApp.Data/Remote) |
| Repository | `OfflineFirstTodoRepository` | [`TodoApp.Data/OfflineFirstTodoRepository.cs`](src/TodoApp.Data/OfflineFirstTodoRepository.cs) |
| Mappers | `TodoMapper` | [`TodoApp.Data/TodoMapper.cs`](src/TodoApp.Data/TodoMapper.cs) |
| Screen state | `TodoListViewModel`, with its rows `TodoRow` and problems `TodoProblem` | [`TodoApp.Presentation/TodoListViewModel.cs`](src/TodoApp.Presentation/TodoListViewModel.cs) |
| Screen | `TodoListWindow`, with the dialogs `RenameWindow` and `ProblemWindow`, and its words in `Names` | [`TodoApp.Views/`](src/TodoApp.Views) |
| Composition root | `AppContainer` | [`TodoApp/CompositionRoot.cs`](src/TodoApp/CompositionRoot.cs) |

C# names an interface with an `I`, so the contracts of the spec's `TodoRepository`, `TodoLocalDataSource` and `TodoRemoteDataSource` are `ITodoRepository`, `ITodoLocalDataSource` and `ITodoRemoteDataSource`.

## Layers

Each layer is its own project, so the compiler checks the rule. `TodoApp.Domain` references nothing; `TodoApp.Data` and `TodoApp.Presentation` reference only `TodoApp.Domain`; `TodoApp.Views` references only `TodoApp.Presentation`, with transitive references off, so a window that names a domain or data type does not compile. The app project, `TodoApp`, references all of them, and only its `CompositionRoot.cs` names Domain and Data. The domain and the presentation target plain `net10.0`, so no Windows or WPF type is in their reach, and a banned-API analyzer ([`src/BannedSymbols.*.txt`](src)) fails their build when they read the clock, make an id, wait on a timer, or touch a file or the network, and the presentation's when it calls a port instead of a use case.

Things worth noticing in this stack:

- **The view model never thinks about threads.** It is made on the window's thread and awaits without `ConfigureAwait(false)`, so every await, each list of `await foreach` too, comes back through the window's `SynchronizationContext` (WPF's `Dispatcher`), and every property changes there. The data layer does its work on the thread pool and hands back only values. No dispatcher appears in the view model, and the tests, which have no window, run the same code.
- **The clock and the ids come from outside.** The use cases take a `TimeProvider` and a `Func<Guid>`, and the view model waits for the next sync with `Task.Delay(interval, clock, token)`. The app passes `TimeProvider.System` and `Guid.NewGuid`; the tests pass a clock that moves one second forward on every reading.
- **The SQL is the data layer's own.** The tables and every query are in `SqliteTodoLocalDataSource`, on Microsoft.Data.Sqlite. Saving is an upsert that marks the to-do pending. A pull's upsert ends in `WHERE todos.pending = 0`, so a change not yet sent is never overwritten, and clearing a pending mark is an `UPDATE` that must match every field that was sent. Rows are read into `TodoRecord`, and only `Todo` values leave; `updated_at` is Unix milliseconds, since SQLite has no date type, and `TodoMapper` translates. One connection does the work, one operation at a time on the thread pool, since SQLite answers synchronously.
- **The JSON is written at build time.** `TodoJsonContext` is a System.Text.Json source generator, and its reading is strict (`RespectRequiredConstructorParameters`, `RespectNullableAnnotations`): an answer with a missing field is a sync failure, not a to-do without a title.
- **One exception crosses the layers.** `TodoError` travels as `TodoException`, and the inner layers catch that type and nothing else. The remote data source turns every HTTP and JSON failure into `SyncFailed` before it leaves. A local database that fails is not one of the spec's errors, so it is not caught: the app stops, as it does when it cannot open the database.
- **Sync failures are a state, not an error.** When the server cannot be reached, the list says so quietly and the changes wait on the device; only problems with something the user did show a dialog.
- **The window binds by name.** WPF's `{Binding}` finds the view model's properties and commands at run time, and a row's buttons reach the window's view model through `RelativeSource`. A done row is a `DataTrigger` in the row's template: the filled circle, the strike-through, and the button's name for a screen reader.
- **The dialogs are the window's own.** WPF has no placeholder text and no content dialog: the window draws a hint over the empty box, and renaming and problems open small windows of their own. A `MessageBox` would not do, since its button speaks the system's language, not the app's.

## Run

Needs Windows 10 or later and the [.NET 10 SDK](https://dotnet.microsoft.com/download/dotnet/10.0).

1. Start a server, for example [`server-python-fastapi`](../server-python-fastapi) (`mise run serve`, port 8000).
2. Build and start the app:

   ```powershell
   dotnet build src/TodoApp
   src\TodoApp\bin\Debug\net10.0-windows\TodoWPFSQLite.exe
   ```

   Or open `TodoApp.slnx` in Visual Studio and run the `TodoApp` project.

The app talks to `http://127.0.0.1:8000`. To use another server, set the environment variable `TODO_SERVER_URL` before starting it. It keeps its database in `%LOCALAPPDATA%\TodoWPFSQLite\Todo.db`.

## Tests

```powershell
dotnet test --project tests/TodoApp.Domain.Tests
dotnet test --project tests/TodoApp.Data.Tests
dotnet test --project tests/TodoApp.Presentation.Tests
```

The tests use xUnit v3 on Microsoft.Testing.Platform (`global.json`), and target `net10.0`, as the layers they test do.

| Tests | What they check |
|---|---|
| `TodoApp.Domain.Tests` | The title rule (exactly the 25 white space characters trimmed, code points counted, half a surrogate pair refused) and the use cases, with a fixed clock |
| `TodoApp.Data.Tests` | The app scenarios A1–A12 of [`spec/scenarios.md`](../spec/scenarios.md), with two devices and an in-memory server; a sync asked for while one runs joins it; the HTTP requests and the JSON the app sends and accepts |
| `TodoApp.Presentation.Tests` | The screen state: rows, problems, the offline state, and a sync after every change |
| `LiveServerTests` (in `TodoApp.Data.Tests`) | Two devices meeting on a real server. Runs only with `TODO_SERVER_URL` set: `$env:TODO_SERVER_URL = "http://127.0.0.1:8000"; dotnet test --project tests/TodoApp.Data.Tests --filter-class TodoApp.Data.Tests.LiveServerTests` |

The fakes the tests share (an in-memory repository and server, and a clock the tests set) are in [`tests/TodoApp.Fakes`](tests/TodoApp.Fakes), which only the test projects reference.
