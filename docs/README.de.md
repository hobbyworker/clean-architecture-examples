# Beispiele für Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <b>Deutsch</b> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

Dieselbe To-do-App, mit Clean Architecture auf dreiundzwanzig Stacks gebaut: drei Server und zwanzig Apps für iOS, macOS, Android, Windows und Linux. Jede App speichert ihre Liste in einer Datenbank auf dem Gerät, funktioniert offline und lässt sich mit jedem der Server synchronisieren, sodass am Ende alle Geräte dieselbe Liste haben. Die Stacks unterscheiden sich, das Verhalten, die Schichten und die Namen der Bausteine nicht.

Eine Serie von Blogbeiträgen in 22 Sprachen geht die Beispiele Stack für Stack durch. Sie beginnt mit drei Beiträgen über Clean Architecture selbst: [ToDo: Clean Architecture (1) Struktur und Begriffe](https://hobbyworker.me/de/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Alle Beiträge der Serie finden Sie in der [Kategorie Clean Architecture](https://hobbyworker.me/de/categories/clean-architecture/).

## Was die Beispiele zeigen

- **Die Abhängigkeitsregel, durchgesetzt vom Build.** Jedes Beispiel verteilt Domain, Data und Presentation auf getrennte Module oder Projekte oder lässt sie bei den Servern und den Linux-Apps von einem Werkzeug prüfen. Code, der gegen die Regel verstößt, lässt sich nicht bauen.
- **Eine Offline-First-Datenschicht.** Die Oberfläche liest nur aus der Datenbank auf dem Gerät. Eine Änderung wird dort gespeichert und als ausstehend markiert; eine Synchronisierung schickt die ausstehenden Änderungen an den Server und holt, was andere Geräte geändert haben. Es gewinnt die Änderung, die zuletzt beim Server ankommt.
- **Überall dieselben Rollen.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` und alle anderen haben in Swift, Kotlin, C#, Python, TypeScript und Java dieselben Namen und dieselben Aufgaben.
- **Eine Entscheidung nach der anderen.** Zwei Beispiele, die sich nur in einer Entscheidung unterscheiden (MVVM oder MV, Core Data oder SwiftData, Room oder SQLDelight, WinUI 3 oder WPF, GTK oder Qt), zeigen, was diese Entscheidung ändert und was gleich bleibt.

## Schichten

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

ein Pfeil bedeutet „kennt“
```

| Schicht | Inhalt | Kennt |
|---|---|---|
| Domain | Das To-do und seine Titelregel, der Repository-Vertrag (ein Port), die Use Cases | nichts |
| Data | Das Repository, das den Vertrag implementiert, die Gerätedatenbank und die Server-API als Datenquellen, die Mapper | Domain |
| Presentation | Der Zustand der Oberfläche: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` und `TodoListIntent` (MVI) | Domain |
| App | Der Composition Root (`AppContainer`) und die Views | alle |

Die Server sind nach derselben Idee aufgebaut: das To-do, die Titelregel, die Use Cases `AcceptChanges` und `GetChanges` und der Store-Vertrag `TodoStore` in der Domain, der Store auf SQLite in der Datenschicht und die HTTP-Routen ganz außen.

## Beispiele

| Ordner | Stack | Datenbank |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | Server: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | Server: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | Server: Java, Spring Boot | SQLite |
| [`ios-swiftui-mvvm-coredata`](../ios-swiftui-mvvm-coredata) | iOS: SwiftUI (MVVM) | Core Data |
| [`ios-swiftui-mv-coredata`](../ios-swiftui-mv-coredata) | iOS: SwiftUI (MV) | Core Data |
| [`ios-swiftui-mvvm-swiftdata`](../ios-swiftui-mvvm-swiftdata) | iOS: SwiftUI (MVVM) | SwiftData |
| [`ios-swiftui-mv-swiftdata`](../ios-swiftui-mv-swiftdata) | iOS: SwiftUI (MV) | SwiftData |
| [`macos-swiftui-mvvm-coredata`](../macos-swiftui-mvvm-coredata) | macOS: SwiftUI (MVVM) | Core Data |
| [`macos-swiftui-mv-coredata`](../macos-swiftui-mv-coredata) | macOS: SwiftUI (MV) | Core Data |
| [`macos-swiftui-mvvm-swiftdata`](../macos-swiftui-mvvm-swiftdata) | macOS: SwiftUI (MVVM) | SwiftData |
| [`macos-swiftui-mv-swiftdata`](../macos-swiftui-mv-swiftdata) | macOS: SwiftUI (MV) | SwiftData |
| [`android-compose-mvvm-room`](../android-compose-mvvm-room) | Android: Jetpack Compose (MVVM) | Room |
| [`android-compose-mvi-room`](../android-compose-mvi-room) | Android: Jetpack Compose (MVI) | Room |
| [`android-compose-mvvm-sqldelight`](../android-compose-mvvm-sqldelight) | Android: Jetpack Compose (MVVM) | SQLDelight |
| [`android-compose-mvi-sqldelight`](../android-compose-mvi-sqldelight) | Android: Jetpack Compose (MVI) | SQLDelight |
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core mit SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite mit reinem SQL |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core mit SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite mit reinem SQL |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite mit reinem SQL |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy mit SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite mit reinem SQL |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy mit SQLite |

Jeder Ordner lässt sich für sich allein bauen und hat eine eigene README: die Rollen in diesem Stack, was daran bemerkenswert ist, wie man das Beispiel startet, und seine Tests. Der Code wiederholt sich bewusst in mehreren Ordnern, damit es reicht, einen einzigen Ordner zu lesen.

## Ausprobieren

1. Starten Sie einen Server. Den Python-Server starten Sie mit [mise](https://mise.jdx.dev/) so:

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Die TypeScript- und Java-Server starten genauso und bieten dieselbe API.
2. Starten Sie eine App. Wie das geht, steht in der README ihres Ordners: Xcode für iOS und macOS, Android Studio oder Gradle für Android, das .NET 10 SDK unter Windows, mise unter Linux.
3. Lassen Sie zwei Apps mit demselben Server laufen, zum Beispiel im iOS-Simulator und im Android-Emulator, und sehen Sie zu, wie eine Änderung in der einen App in der anderen ankommt.

## Spezifikation und Tests

- [`spec/`](../spec) ist das, woran sich jedes Beispiel hält: die App, das To-do und seine Titelregel, die Use Cases, die Rollen und ihre Namen, die Schichten, die Sync-Regeln, die API ([`openapi.yaml`](../spec/openapi.yaml)) und die Szenarien ([`scenarios.md`](../spec/scenarios.md)).
- Jeder Server besteht dieselben HTTP-Tests, [`spec/api-tests`](../spec/api-tests), die gegen ihn selbst laufen.
- Jede App testet die App-Szenarien A1–A12 mit zwei Geräten und einem In-Memory-Server und trifft in einem weiteren Test auf einen echten Server.
- Jeder Ordner hat einen eigenen GitHub-Actions-Workflow mit den Tests, dem Build und dem Test gegen einen echten Server.

## Versionen

Releases werden nach Datum als `YEAR.MONTH.N` getaggt, beginnend mit `2026.12.0`. Ein Fix im selben Monat bekommt das nächste N (`2026.12.1`); das erste Release eines späteren Monats beginnt wieder bei 0 (`2027.01.0`). Jeder Blogbeitrag verlinkt auf das Tag, auf dessen Stand er geschrieben wurde, sodass Beitrag und Code immer zusammenpassen. In [CHANGELOG.md](../CHANGELOG.md) steht, was jedes Tag geändert hat.

## Lizenz

[MIT](../LICENSE)
