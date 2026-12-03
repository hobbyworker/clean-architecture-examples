# android-compose-mvi-sqldelight

The to-do app of this repository for Android: Jetpack Compose with MVI, SQLDelight on the device, and any server in this repository. It follows [`spec/`](../spec).

## Roles

| Role | Here | Where |
|---|---|---|
| To-do entity | `Todo` | [`domain/…/Todo.kt`](domain/src/main/kotlin/com/example/todo/domain/Todo.kt) |
| Errors | `TodoError` | [`domain/…/TodoError.kt`](domain/src/main/kotlin/com/example/todo/domain/TodoError.kt) |
| Title rule | `TodoTitle` | [`domain/…/TodoTitle.kt`](domain/src/main/kotlin/com/example/todo/domain/TodoTitle.kt) |
| Repository contract | `TodoRepository` | [`domain/…/TodoRepository.kt`](domain/src/main/kotlin/com/example/todo/domain/TodoRepository.kt) |
| Use cases | `ObserveTodos`, `AddTodo`, `RenameTodo`, `SetTodoDone`, `DeleteTodo`, `SyncTodos` | [`domain/…/TodoUseCases.kt`](domain/src/main/kotlin/com/example/todo/domain/TodoUseCases.kt) |
| Local data source | `SqlDelightTodoLocalDataSource`, with the SQL in `Todo.sq` and the code SQLDelight generates from it: `TodoDatabase`, `TodoQueries` and the database model `TodoEntity` | [`data/…/local/`](data/src/main/kotlin/com/example/todo/data/local), [`Todo.sq`](data/src/main/sqldelight/com/example/todo/data/local/Todo.sq) |
| Remote data source | `RetrofitTodoRemoteDataSource`, with the API models `TodoDto` and the Retrofit interface `TodoApi` | [`data/…/remote/`](data/src/main/kotlin/com/example/todo/data/remote) |
| Repository | `OfflineFirstTodoRepository` | [`data/…/OfflineFirstTodoRepository.kt`](data/src/main/kotlin/com/example/todo/data/OfflineFirstTodoRepository.kt) |
| Mappers | `TodoMapper` | [`data/…/TodoMapper.kt`](data/src/main/kotlin/com/example/todo/data/TodoMapper.kt) |
| Screen state | `TodoListState` and `TodoListIntent`, with the reducer `TodoListReducer`, held by `TodoListViewModel` | [`presentation/…/presentation/`](presentation/src/main/kotlin/com/example/todo/presentation) |
| Screen | `TodoListScreen`, with its words in `strings.xml` | [`app/…/TodoListScreen.kt`](app/src/main/kotlin/com/example/todo/app/TodoListScreen.kt), [`strings.xml`](app/src/main/res/values/strings.xml) |
| Composition root | `AppContainer` | [`app/…/AppContainer.kt`](app/src/main/kotlin/com/example/todo/app/AppContainer.kt) |

## Layers

One Gradle module per layer. `domain` is plain Kotlin for the JVM, not an Android module, and uses nothing but Kotlin's coroutines; `data` and `presentation` use only `domain`; `app` uses all three. Gradle enforces the rule: a module sees only the modules its build file lists, so code that breaks it does not compile (a class of `data` used in `presentation` is an "Unresolved reference"). In `app`, only `AppContainer` uses `data`; the screen uses only `presentation`.

**MVI and MVVM.** In this sample (MVI), the screen gets one immutable `TodoListState` and has one way in, `TodoListViewModel.onIntent`, which takes a `TodoListIntent`: what the user did or what happened to the screen. The view model turns each intent into work for the use cases, and every outcome, a new list from the database included, goes through `TodoListReducer.reduce`, a pure function of the last state and what happened; it is the only place a new state is made, so it can be tested on its own. The MVVM samples keep the same roles but expose a few separate `StateFlow`s and a method for each action, and each method changes the values it concerns. Both wrap the state in an androidx `ViewModel`, so it outlives a rotation.

Things worth noticing in this stack:

- **SQL first.** The tables and the queries are SQL in [`Todo.sq`](data/src/main/sqldelight/com/example/todo/data/local/Todo.sq). SQLDelight checks them when the module compiles and generates `TodoDatabase`, a typed function for each query (`TodoQueries`), and a class for each table's row (`TodoEntity`). It cannot make those classes `internal`, so keeping them inside the data layer is this sample's rule, not the compiler's: only `SqlDelightTodoLocalDataSource` and `TodoMapper` use them.
- **The list follows the database.** `asFlow().mapToList()` runs the query again whenever a statement changes its table; the view model reduces each new list into the state, and the screen collects the state while it is started.
- **A blocking driver behind suspending functions.** The Android driver answers synchronously, so `SqlDelightTodoLocalDataSource` runs every call on `Dispatchers.IO`, and the screen never waits on the database.
- **The tests run on this computer's SQLite.** The same generated code runs on JDBC (`JdbcSqliteDriver`), so the scenarios A1–A12 need neither an emulator nor Robolectric.
- **Retrofit, OkHttp and kotlinx.serialization** for HTTP, the stack most Android apps use: the routes of `openapi.yaml` are a Kotlin interface, the JSON models are generated at compile time without reflection, and OkHttp's MockWebServer checks the requests in tests. The API models never leave the `data` module.
- **Android 17 asks before the local network.** An app that targets API 37 cannot reach the local network until the user allows it ("Nearby devices"), and a blocked connection times out instead of failing. The servers of this repository run on your computer, so `MainActivity` asks for `ACCESS_LOCAL_NETWORK` when the app first opens and syncs as soon as it is allowed. A server on the internet would not need it.
- **Sync failures are a state, not an error.** When the server cannot be reached, the list says so quietly and the changes wait on the device; only problems with something the user did show an alert.

## Run

1. Start a server, for example [`server-python-fastapi`](../server-python-fastapi) (`mise run serve`, port 8000).
2. Open this folder in Android Studio and run `app` on an emulator, or install it from the command line (JDK 21, Android SDK platform 37.1):

   ```sh
   ./gradlew :app:installDebug
   ```

The first time it opens on Android 17, the app asks to find and connect to nearby devices; allow it so it can reach the server on your computer. It runs on Android 8.0 (API 26) or later.

The app talks to `http://10.0.2.2:8000`: `10.0.2.2` is your computer as the Android emulator sees it. The address is `BuildConfig.TODO_SERVER_URL`, set from the Gradle property `todoServerUrl`, so another server needs no edit (or put `todoServerUrl=` in `~/.gradle/gradle.properties`):

```sh
./gradlew :app:installDebug -PtodoServerUrl=http://10.0.2.2:8001
```

Plain HTTP is allowed only to `10.0.2.2`, `127.0.0.1` and `localhost` ([`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml)); any other server needs HTTPS. On a phone connected by USB, `adb reverse tcp:8000 tcp:8000` and `-PtodoServerUrl=http://127.0.0.1:8000` reach the server on your computer.

The application ID is `com.example.todo.mvi.sqldelight`, so the four Android samples can be installed side by side.

## Tests

```sh
./gradlew test
```

| Tests | What they check |
|---|---|
| `:domain` (`TodoTitleTest`, `UseCaseTest`) | The title rule and the use cases, with a fixed clock |
| `:data` (`SyncScenarioTest`, `RemoteApiTest`) | The app scenarios A1–A12 of [`spec/scenarios.md`](../spec/scenarios.md), with two devices on SQLDelight (JDBC SQLite on this computer) and an in-memory server; the HTTP requests and the JSON the app sends, against MockWebServer |
| `:presentation` (`TodoListViewModelTest`) | The screen state, intents in and one state out: rows, problems, the offline state, a sync after every change and every minute while shown; the reducer on its own |
| `:data` (`LiveServerTest`) | Two devices meeting on a real server. Runs only with `TODO_SERVER_URL` set: `TODO_SERVER_URL=http://127.0.0.1:8000 ./gradlew :data:testDebugUnitTest --tests '*LiveServerTest'` |

The shared test doubles, `FakeTodoRepository` and `TestClock`, are the test fixtures of `:domain` ([`domain/src/testFixtures`](domain/src/testFixtures/kotlin/com/example/todo/testing)); the app never links them.

Build the app without opening Android Studio:

```sh
./gradlew :app:assembleDebug
```
