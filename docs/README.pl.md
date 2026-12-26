# Przykłady Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <b>Polski</b> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

Ta sama aplikacja z listą zadań, zbudowana zgodnie z Clean Architecture na dwudziestu trzech stosach technologicznych: trzy serwery i dwadzieścia aplikacji na iOS, macOS, Androida, Windows i Linuksa. Każda aplikacja trzyma swoją listę w bazie danych na urządzeniu, działa offline i synchronizuje się z dowolnym z serwerów, więc w końcu każde urządzenie ma tę samą listę. Stosy technologiczne się różnią, ale zachowanie, warstwy i nazwy elementów pozostają te same.

Seria wpisów na blogu, w 18 językach, omawia przykłady stos po stosie. Zaczyna się od trzech wpisów o samej Clean Architecture: [ToDo: Clean Architecture (1) Struktura i pojęcia](https://hobbyworker.me/pl/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Wszystkie wpisy z serii znajdziesz w [kategorii Clean Architecture](https://hobbyworker.me/pl/categories/clean-architecture/).

## Co pokazują przykłady

- **Reguła zależności pilnowana przez build.** Każdy przykład umieszcza Domain, Data i Presentation w osobnych modułach lub projektach, a w przypadku serwerów i aplikacji na Linuksa sprawdza je narzędzie. Kod łamiący regułę nie zbuduje się.
- **Warstwa danych w podejściu offline-first.** Ekran czyta wyłącznie z bazy danych na urządzeniu. Zmiana jest tam zapisywana i oznaczana jako oczekująca; synchronizacja wysyła oczekujące zmiany na serwer i pobiera to, co zmieniły inne urządzenia. Wygrywa zmiana, którą serwer otrzyma jako ostatnią.
- **Wszędzie te same role.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` i pozostałe mają te same nazwy i te same odpowiedzialności w Swifcie, Kotlinie, C#, Pythonie, TypeScripcie i Javie.
- **Jeden wybór naraz.** Dwa przykłady różniące się jednym wyborem (MVVM czy MV, Core Data czy SwiftData, Room czy SQLDelight, WinUI 3 czy WPF, GTK czy Qt) pokazują, co ten wybór zmienia, a co zostaje bez zmian.

## Warstwy

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

strzałka oznacza „zna”
```

| Warstwa | Zawartość | Zna |
|---|---|---|
| Domain | Zadanie i reguła jego tytułu, kontrakt repozytorium (port), przypadki użycia | nic |
| Data | Repozytorium implementujące kontrakt, baza danych urządzenia i API serwera jako źródła danych, mappery | Domain |
| Presentation | Stan ekranu: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` i `TodoListIntent` (MVI) | Domain |
| App | Composition root (`AppContainer`) i widoki | wszystkie |

Serwery opierają się na tej samej idei: zadanie, reguła tytułu, przypadki użycia `AcceptChanges` i `GetChanges` oraz kontrakt magazynu `TodoStore` w domenie, magazyn oparty na SQLite w warstwie danych, a trasy HTTP na zewnątrz.

## Przykłady

| Folder | Stos technologiczny | Baza danych |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | Serwer: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | Serwer: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | Serwer: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core z SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite z czystym SQL |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core z SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite z czystym SQL |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite z czystym SQL |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy z SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite z czystym SQL |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy z SQLite |

Każdy folder buduje się samodzielnie i ma własne README: role w tym stosie, na co warto w nim zwrócić uwagę, jak uruchomić przykład i jego testy. Kod celowo powtarza się w różnych folderach, żeby wystarczyło przeczytać jeden z nich.

## Wypróbuj

1. Uruchom serwer, na przykład ten w Pythonie, za pomocą [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Serwery w TypeScripcie i Javie uruchamiają się tak samo i udostępniają to samo API.
2. Uruchom aplikację. Jak to zrobić, opisuje README w jej folderze: Xcode dla iOS i macOS, Android Studio lub Gradle dla Androida, .NET 10 SDK w systemie Windows, mise w systemie Linux.
3. Uruchom dwie aplikacje połączone z tym samym serwerem, na przykład w symulatorze iOS i emulatorze Androida, i zobacz, jak zmiana wprowadzona w jednej dociera do drugiej.

## Specyfikacja i testy

- [`spec/`](../spec) opisuje to, czego trzyma się każdy przykład: aplikację, zadanie i regułę jego tytułu, przypadki użycia, role i ich nazwy, warstwy, zasady synchronizacji, API ([`openapi.yaml`](../spec/openapi.yaml)) i scenariusze ([`scenarios.md`](../spec/scenarios.md)).
- Każdy serwer przechodzi te same testy HTTP, [`spec/api-tests`](../spec/api-tests), uruchamiane na nim samym.
- Każda aplikacja testuje scenariusze dla aplikacji A1–A12 z dwoma urządzeniami i serwerem w pamięci, a w jeszcze jednym teście łączy się z prawdziwym serwerem.
- Każdy folder ma własny workflow GitHub Actions: testy, build i test z prawdziwym serwerem.

## Wersje

Wydania są oznaczane tagami według daty w formacie `YEAR.MONTH.N`, począwszy od `2026.12.0`. Poprawka w tym samym miesiącu dostaje kolejne N (`2026.12.1`); pierwsze wydanie w późniejszym miesiącu znów zaczyna od 0 (`2027.01.0`). Każdy wpis na blogu linkuje do tagu, na podstawie którego powstał, więc wpis i kod zawsze do siebie pasują. W [CHANGELOG.md](../CHANGELOG.md) znajdziesz, co zmienił każdy tag.

## Licencja

[MIT](../LICENSE)
