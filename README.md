# Clean Architecture examples

<p><b>English</b> · <a href="docs/README.ko.md">한국어</a> · <a href="docs/README.ar.md">العربية</a> · <a href="docs/README.de.md">Deutsch</a> · <a href="docs/README.es.md">Español</a> · <a href="docs/README.es-419.md">Español (Latinoamérica)</a> · <a href="docs/README.fr.md">Français</a> · <a href="docs/README.id.md">Bahasa Indonesia</a> · <a href="docs/README.it.md">Italiano</a> · <a href="docs/README.ja.md">日本語</a> · <a href="docs/README.pl.md">Polski</a> · <a href="docs/README.pt-BR.md">Português (Brasil)</a> · <a href="docs/README.pt-PT.md">Português (Portugal)</a> · <a href="docs/README.ru.md">Русский</a> · <a href="docs/README.th.md">ไทย</a> · <a href="docs/README.vi.md">Tiếng Việt</a> · <a href="docs/README.zh-Hans.md">简体中文</a> · <a href="docs/README.zh-Hant.md">繁體中文</a></p>

The same to-do app, built with Clean Architecture on twenty-three stacks: three servers, and twenty apps for iOS, macOS, Android, Windows and Linux. Each app keeps its list in a database on the device, works offline, and syncs with any of the servers, so every device ends up with the same list. The stacks differ; the behavior, the layers and the names of the parts do not.

A series of blog posts, in 22 languages, walks through the samples one stack at a time. It starts with three posts on Clean Architecture itself: [ToDo: Clean Architecture (1) Structure and Terms](https://hobbyworker.me/en/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Every post of the series is in the [Clean Architecture category](https://hobbyworker.me/en/categories/clean-architecture/).

## What the samples show

- **The dependency rule, kept by the build.** Every sample puts Domain, Data and Presentation in separate modules or projects, or, on the servers and in the Linux apps, checks them with a tool. Code that breaks the rule does not build.
- **An offline-first data layer.** The screen reads only the database on the device. A change is saved there and marked pending; a sync pushes the pending changes to the server and pulls what other devices changed. The change the server receives last wins.
- **The same roles everywhere.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` and the rest have the same names and the same jobs in Swift, Kotlin, C#, Python, TypeScript and Java.
- **One choice at a time.** Two samples that differ in one choice (MVVM or MV, Core Data or SwiftData, Room or SQLDelight, WinUI 3 or WPF, GTK or Qt) show what that choice changes and what stays the same.

## Layers

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

an arrow means "knows about"
```

| Layer | Holds | Knows about |
|---|---|---|
| Domain | The to-do and its title rule, the repository contract (a port), the use cases | nothing |
| Data | The repository that implements the contract, the device database and the server API as data sources, the mappers | Domain |
| Presentation | The screen state: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` and `TodoListIntent` (MVI) | Domain |
| App | The composition root (`AppContainer`) and the views | all of them |

The servers follow the same idea: the to-do, the title rule, the use cases `AcceptChanges` and `GetChanges` and the store contract `TodoStore` in the domain, the store on SQLite in the data layer, and the HTTP routes outside.

## Samples

| Folder | Stack | Database |
|---|---|---|
| [`server-python-fastapi`](server-python-fastapi) | Server: Python, FastAPI | SQLite |
| [`server-ts-express`](server-ts-express) | Server: TypeScript, Express | SQLite |
| [`server-java-spring`](server-java-spring) | Server: Java, Spring Boot | SQLite |
| [`ios-swiftui-mvvm-coredata`](ios-swiftui-mvvm-coredata) | iOS: SwiftUI (MVVM) | Core Data |
| [`ios-swiftui-mv-coredata`](ios-swiftui-mv-coredata) | iOS: SwiftUI (MV) | Core Data |
| [`ios-swiftui-mvvm-swiftdata`](ios-swiftui-mvvm-swiftdata) | iOS: SwiftUI (MVVM) | SwiftData |
| [`ios-swiftui-mv-swiftdata`](ios-swiftui-mv-swiftdata) | iOS: SwiftUI (MV) | SwiftData |
| [`macos-swiftui-mvvm-coredata`](macos-swiftui-mvvm-coredata) | macOS: SwiftUI (MVVM) | Core Data |
| [`macos-swiftui-mv-coredata`](macos-swiftui-mv-coredata) | macOS: SwiftUI (MV) | Core Data |
| [`macos-swiftui-mvvm-swiftdata`](macos-swiftui-mvvm-swiftdata) | macOS: SwiftUI (MVVM) | SwiftData |
| [`macos-swiftui-mv-swiftdata`](macos-swiftui-mv-swiftdata) | macOS: SwiftUI (MV) | SwiftData |
| [`android-compose-mvvm-room`](android-compose-mvvm-room) | Android: Jetpack Compose (MVVM) | Room |
| [`android-compose-mvi-room`](android-compose-mvi-room) | Android: Jetpack Compose (MVI) | Room |
| [`android-compose-mvvm-sqldelight`](android-compose-mvvm-sqldelight) | Android: Jetpack Compose (MVVM) | SQLDelight |
| [`android-compose-mvi-sqldelight`](android-compose-mvi-sqldelight) | Android: Jetpack Compose (MVI) | SQLDelight |
| [`windows-winui-mvvm-efcore`](windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core with SQLite |
| [`windows-winui-mvvm-sqlite`](windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite with plain SQL |
| [`windows-wpf-mvvm-efcore`](windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core with SQLite |
| [`windows-wpf-mvvm-sqlite`](windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite with plain SQL |
| [`linux-gtk-mvvm-sqlite`](linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite with plain SQL |
| [`linux-gtk-mvvm-sqlalchemy`](linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy with SQLite |
| [`linux-qt-mvvm-sqlite`](linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite with plain SQL |
| [`linux-qt-mvvm-sqlalchemy`](linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy with SQLite |

Each folder builds on its own and has its own README: the roles in that stack, what is worth noticing in it, how to run it, and its tests. Code repeats across folders on purpose, so that one folder is enough to read.

## Try it

1. Start a server. The Python one, with [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   The TypeScript and Java servers start the same way and answer the same API.
2. Run an app. Its folder's README says how: Xcode for iOS and macOS, Android Studio or Gradle for Android, the .NET 10 SDK on Windows, mise on Linux.
3. Run two apps against the same server, for example the iOS simulator and the Android emulator, and watch a change made on one reach the other.

## Spec and tests

- [`spec/`](spec) is what every sample follows: the app, the to-do and its title rule, the use cases, the roles and their names, the layers, the sync rules, the API ([`openapi.yaml`](spec/openapi.yaml)) and the scenarios ([`scenarios.md`](spec/scenarios.md)).
- Every server passes the same HTTP tests, [`spec/api-tests`](spec/api-tests), run against itself.
- Every app tests the app scenarios A1–A12 with two devices and an in-memory server, and meets a real server in one more test.
- Every folder has its own GitHub Actions workflow: the tests, the build, and the test against a real server.

## Versions

Releases are tagged by date as `YEAR.MONTH.N`, starting with `2026.12.0`. A fix in the same month takes the next N (`2026.12.1`); the first release of a later month starts again at 0 (`2027.01.0`). Each blog post links to the tag it was written against, so the post and the code always match. [CHANGELOG.md](CHANGELOG.md) lists what each tag changed.

## License

[MIT](LICENSE)
