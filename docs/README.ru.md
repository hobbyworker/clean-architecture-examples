# Примеры Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <b>Русский</b> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

Одно и то же приложение со списком задач, построенное по Clean Architecture на двадцати трёх стеках: три сервера и двадцать приложений для iOS, macOS, Android, Windows и Linux. Каждое приложение хранит свой список в базе данных на устройстве, работает офлайн и синхронизируется с любым из серверов, так что в итоге на всех устройствах оказывается один и тот же список. Стеки разные, а поведение, слои и названия компонентов — одни и те же.

Серия статей в блоге на 18 языках разбирает примеры стек за стеком. Она начинается с трёх статей о самой Clean Architecture: [ToDo: Clean Architecture (1) Структура и термины](https://hobbyworker.me/ru/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Все статьи серии собраны в [категории Clean Architecture](https://hobbyworker.me/ru/categories/clean-architecture/).

## Что показывают примеры

- **Правило зависимостей проверяет сборка.** Каждый пример разносит Domain, Data и Presentation по отдельным модулям или проектам, а на серверах и в приложениях для Linux их проверяет специальный инструмент. Код, который нарушает правило, не соберётся.
- **Слой данных по принципу offline-first.** Экран читает данные только из базы на устройстве. Изменение сохраняется в ней и помечается как ожидающее отправки; синхронизация отправляет такие изменения на сервер и забирает то, что изменили другие устройства. Побеждает изменение, которое сервер получил последним.
- **Везде одни и те же роли.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` и остальные называются одинаково и отвечают за одно и то же в Swift, Kotlin, C#, Python, TypeScript и Java.
- **Один выбор за раз.** Два примера, которые различаются одним выбором (MVVM или MV, Core Data или SwiftData, Room или SQLDelight, WinUI 3 или WPF, GTK или Qt), показывают, что этот выбор меняет, а что остаётся прежним.

## Слои

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

стрелка означает «знает о»
```

| Слой | Что содержит | О чём знает |
|---|---|---|
| Domain | Задачу и правило для её названия, контракт репозитория (порт), варианты использования | ни о чём |
| Data | Репозиторий, реализующий контракт, базу данных на устройстве и API сервера как источники данных, мапперы | о Domain |
| Presentation | Состояние экрана: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` и `TodoListIntent` (MVI) | о Domain |
| App | Корень композиции (`AppContainer`) и представления | обо всех |

Серверы устроены по тому же принципу: задача, правило для названия, варианты использования `AcceptChanges` и `GetChanges` и контракт хранилища `TodoStore` — в домене, хранилище на SQLite — в слое данных, а HTTP-маршруты — снаружи.

## Примеры

| Папка | Стек | База данных |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | Сервер: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | Сервер: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | Сервер: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core с SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite с чистым SQL |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core с SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite с чистым SQL |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite с чистым SQL |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy с SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite с чистым SQL |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy с SQLite |

Каждая папка собирается сама по себе и содержит свой README: роли в этом стеке, на что в нём стоит обратить внимание, как его запустить и какие у него тесты. Код намеренно повторяется из папки в папку, чтобы достаточно было прочитать одну.

## Как попробовать

1. Запустите сервер. Сервер на Python — через [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Серверы на TypeScript и Java запускаются так же и реализуют тот же API.
2. Запустите приложение. Как это сделать, написано в README его папки: Xcode для iOS и macOS, Android Studio или Gradle для Android, .NET 10 SDK в Windows, mise в Linux.
3. Запустите два приложения, подключённые к одному серверу, например в симуляторе iOS и эмуляторе Android, и посмотрите, как изменение, сделанное в одном, доходит до другого.

## Спецификация и тесты

- [`spec/`](../spec) — то, чему следует каждый пример: приложение, задача и правило для её названия, варианты использования, роли и их имена, слои, правила синхронизации, API ([`openapi.yaml`](../spec/openapi.yaml)) и сценарии ([`scenarios.md`](../spec/scenarios.md)).
- Каждый сервер проходит одни и те же HTTP-тесты, [`spec/api-tests`](../spec/api-tests), которые запускаются на нём самом.
- Каждое приложение проверяет сценарии для приложений A1–A12 с двумя устройствами и сервером в памяти, а ещё в одном тесте работает с настоящим сервером.
- У каждой папки свой workflow в GitHub Actions: тесты, сборка и тест с настоящим сервером.

## Версии

Релизы помечаются тегами по дате в формате `YEAR.MONTH.N`, начиная с `2026.12.0`. Исправление в том же месяце получает следующее значение N (`2026.12.1`); первый релиз более позднего месяца снова начинается с 0 (`2027.01.0`). Каждая статья в блоге ссылается на тег, под который она написана, поэтому статья и код всегда совпадают. В [CHANGELOG.md](../CHANGELOG.md) перечислено, что изменилось в каждом теге.

## Лицензия

[MIT](../LICENSE)
