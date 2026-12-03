# macos-swiftui-mv-swiftdata

The to-do app of this repository for macOS: SwiftUI with MV (model and view, no view model), SwiftData on the device, and any server in this repository. It follows [`spec/`](../spec).

## Roles

| Role | Here | Where |
|---|---|---|
| To-do entity | `Todo` | [`Domain/Entities/Todo.swift`](Packages/TodoKit/Sources/Domain/Entities/Todo.swift) |
| Errors | `TodoError` | [`Domain/Entities/TodoError.swift`](Packages/TodoKit/Sources/Domain/Entities/TodoError.swift) |
| Title rule | `TodoTitle` | [`Domain/Entities/TodoTitle.swift`](Packages/TodoKit/Sources/Domain/Entities/TodoTitle.swift) |
| Repository contract | `TodoRepository` | [`Domain/Repositories/TodoRepository.swift`](Packages/TodoKit/Sources/Domain/Repositories/TodoRepository.swift) |
| Use cases | `ObserveTodos`, `AddTodo`, `RenameTodo`, `SetTodoDone`, `DeleteTodo`, `SyncTodos` | [`Domain/UseCases/TodoUseCases.swift`](Packages/TodoKit/Sources/Domain/UseCases/TodoUseCases.swift) |
| Local data source | `SwiftDataTodoLocalDataSource`, a model actor, with the database model `TodoRecord` (`@Model`) | [`DataLayer/Local/`](Packages/TodoKit/Sources/DataLayer/Local) |
| Remote data source | `URLSessionTodoRemoteDataSource`, with the API models `TodoDTO` | [`DataLayer/Remote/`](Packages/TodoKit/Sources/DataLayer/Remote) |
| Repository | `OfflineFirstTodoRepository` | [`DataLayer/OfflineFirstTodoRepository.swift`](Packages/TodoKit/Sources/DataLayer/OfflineFirstTodoRepository.swift) |
| Mappers | `TodoMapper` | [`DataLayer/TodoMapper.swift`](Packages/TodoKit/Sources/DataLayer/TodoMapper.swift) |
| Screen state | `TodoListModel`, an `@Observable` model in the environment | [`Presentation/TodoListModel.swift`](Packages/TodoKit/Sources/Presentation/TodoListModel.swift) |
| Screen | `TodoListView`, with its own state in `@State` and its words in `Names` | [`TodoApp/Views/`](TodoApp/Views) |
| Composition root | `AppContainer` | [`TodoApp/App/CompositionRoot.swift`](TodoApp/App/CompositionRoot.swift) |

## Layers

[`Packages/TodoKit`](Packages/TodoKit) has one module per layer: `Domain` depends on nothing, and `DataLayer` and `Presentation` depend only on `Domain`. The build checks the rule when SwiftPM's import check is on, as in the commands below and in CI: a module that imports a layer it does not depend on fails to build. Without the check, SwiftPM lets a module import another module of the package that happens to be built. The app target links all three modules; only `CompositionRoot.swift` imports `Domain` and `DataLayer`, and the views import only `Presentation`.

Things worth noticing in this stack:

- **The model is shared; the screen's own state stays in the view.** `TodoListModel` holds the list, the sync state and the actions. [`TodoApp.swift`](TodoApp/App/TodoApp.swift) puts it into the environment once, and the view reads it with `@Environment`. What only the screen needs (the text being typed, the to-do being renamed, the failure to show) is the view's `@State`. "MV" is not an Apple term; it is the community's name for this way of writing SwiftUI, the one Apple's documentation shows with `@Observable` models.
- **Actions throw; the view decides what to show.** Each action of the model throws a `TodoListModel.Failure` to the view that started it, and returns as soon as the change is saved on the device. The sync that sends the change runs on its own, so a slow or absent server never holds up the screen.
- **What the view decides is not covered by the package tests.** Emptying the field after a successful add, or picking the alert for a failure, lives in the view. The tests cover the model: the items, the failure each action throws, the offline state, and the sync after every change.
- **`@Model` objects stay inside the data layer.** `SwiftDataTodoLocalDataSource` is a model actor (`@ModelActor`): all the SwiftData work runs on its own `ModelContext`, and only `Todo` values leave it. The views never see a `@Model` object.
- **No `@Query` in the views, even in MV.** MV and SwiftData are often shown together with `@Query`, which reads the store straight into a view. Here the model gets its list from the `ObserveTodos` use case: the data source sends the new list to its observers after every write, so the views do not know SwiftData is there.
- **The database model has its own names.** On macOS 26, SwiftData gave back `false` for a property named `deleted` once it was saved as `true` (the name of `NSManagedObject.isDeleted`), so a deletion never reached the server; macOS 27 reads it correctly. The app runs from macOS 15, so the spec's `deleted` is stored as `removed`, as in the Core Data samples, and `TodoMapper` translates. Scenario A12, a deletion reaching another device, checks it.
- **The `@Model` classes are the schema** ([`TodoStoreModel.swift`](Packages/TodoKit/Sources/DataLayer/Local/TodoStoreModel.swift)), so `swift test` builds and tests the package without Xcode.
- **Only the app target is macOS's own.** The window, the context menu for renaming and deleting, the Sync button (⌘R) and the sync when the app becomes active are in [`TodoApp/`](TodoApp); the packages know nothing about the platform.
- **The app is sandboxed.** The store lives in Application Support inside the app's container, and the one permission it adds is outgoing connections, for the server (`ENABLE_OUTGOING_NETWORK_CONNECTIONS`).
- **Sync failures are a state, not an error.** When the server cannot be reached, the list says so quietly and the changes wait on the device; only problems with something the user did show an alert.

## Run

1. Start a server, for example [`server-python-fastapi`](../server-python-fastapi) (`mise run serve`, port 8000).
2. Open `TodoApp.xcodeproj` in Xcode (made with Xcode 27.2; macOS 15 or later) and run it.

The app is signed to run locally, so it runs without a team. To sign it as yours, choose your team under Signing & Capabilities. The bundle identifier is `com.example.TodoMacMVSwiftData` followed by your team ID (`SAMPLE_CODE_DISAMBIGUATOR`, as in Apple's sample code), so it is yours alone.

The app talks to `http://127.0.0.1:8000`, the Info.plist key `TodoServerURL`. To use another server without changing it, set the environment variable `TODO_SERVER_URL` in the scheme, or start the built app with `open --env TODO_SERVER_URL=http://127.0.0.1:8001 TodoApp.app`.

## Tests

```sh
cd Packages/TodoKit
swift test --explicit-target-dependency-import-check error
```

| Tests | What they check |
|---|---|
| `DomainTests` | The title rule and the use cases, with a fixed clock |
| `DataLayerTests` | The app scenarios A1–A12 of [`spec/scenarios.md`](../spec/scenarios.md), with two devices and an in-memory server; the HTTP requests and the JSON the app sends |
| `PresentationTests` | The model: items, the failure each action throws, the offline state, and a sync after every change |
| `LiveServerTests` | Two devices meeting on a real server. Runs only with `TODO_SERVER_URL` set: `TODO_SERVER_URL=http://127.0.0.1:8000 swift test --filter LiveServerTests` |

Build the app without opening Xcode:

```sh
xcodebuild -project TodoApp.xcodeproj -scheme TodoApp -destination 'platform=macOS' build
```
