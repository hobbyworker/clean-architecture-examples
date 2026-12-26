# Esempi di Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <b>Italiano</b> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

La stessa app di to-do list, costruita con la Clean Architecture su ventitré stack: tre server e venti app per iOS, macOS, Android, Windows e Linux. Ogni app tiene la sua lista in un database sul dispositivo, funziona offline e si sincronizza con uno qualsiasi dei server, così alla fine tutti i dispositivi hanno la stessa lista. Gli stack cambiano, ma il comportamento, i livelli e i nomi delle parti restano gli stessi.

Una serie di articoli sul blog, in 18 lingue, presenta gli esempi uno stack alla volta. Si comincia con tre articoli sulla Clean Architecture in sé: [ToDo: Clean Architecture (1) Struttura e termini](https://hobbyworker.me/it/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Tutti gli articoli della serie si trovano nella [categoria Clean Architecture](https://hobbyworker.me/it/categories/clean-architecture/).

## Cosa mostrano gli esempi

- **La regola delle dipendenze, garantita dalla build.** Ogni esempio mette Domain, Data e Presentation in moduli o progetti separati oppure, sui server e nelle app per Linux, li controlla con uno strumento. Il codice che viola la regola non passa la build.
- **Un livello dati offline-first.** La schermata legge solo il database sul dispositivo. Una modifica viene salvata lì e segnata come in sospeso; una sincronizzazione invia al server le modifiche in sospeso e scarica quelle fatte dagli altri dispositivi. Vince la modifica che il server riceve per ultima.
- **Gli stessi ruoli ovunque.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` e gli altri hanno gli stessi nomi e gli stessi compiti in Swift, Kotlin, C#, Python, TypeScript e Java.
- **Una scelta alla volta.** Due esempi che differiscono per una sola scelta (MVVM o MV, Core Data o SwiftData, Room o SQLDelight, WinUI 3 o WPF, GTK o Qt) mostrano cosa cambia con quella scelta e cosa resta uguale.

## Livelli

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

una freccia significa «conosce»
```

| Livello | Contiene | Conosce |
|---|---|---|
| Domain | L'attività e la regola del suo titolo, il contratto del repository (una porta), i casi d'uso | niente |
| Data | Il repository che implementa il contratto, il database del dispositivo e l'API del server come sorgenti dati, i mapper | Domain |
| Presentation | Lo stato della schermata: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` e `TodoListIntent` (MVI) | Domain |
| App | La composition root (`AppContainer`) e le view | tutti |

I server seguono la stessa idea: l'attività, la regola del titolo, i casi d'uso `AcceptChanges` e `GetChanges` e il contratto dello store `TodoStore` nel dominio, lo store su SQLite nel livello dati e le route HTTP all'esterno.

## Esempi

| Cartella | Stack | Database |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core con SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite con SQL puro |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core con SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite con SQL puro |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite con SQL puro |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy con SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite con SQL puro |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy con SQLite |

Ogni cartella ha una build indipendente e un proprio README: i ruoli in quello stack, cosa vale la pena notare, come avviarlo e i suoi test. Il codice si ripete apposta da una cartella all'altra, così basta leggerne una sola.

## Provalo

1. Avvia un server. Quello in Python, con [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   I server TypeScript e Java si avviano allo stesso modo ed espongono la stessa API.
2. Avvia un'app. Il README della sua cartella spiega come: Xcode per iOS e macOS, Android Studio o Gradle per Android, l'SDK .NET 10 su Windows, mise su Linux.
3. Avvia due app collegate allo stesso server, per esempio nel simulatore iOS e nell'emulatore Android, e guarda una modifica fatta in una arrivare nell'altra.

## Specifica e test

- [`spec/`](../spec) è ciò a cui si attiene ogni esempio: l'app, l'attività e la regola del suo titolo, i casi d'uso, i ruoli e i loro nomi, i livelli, le regole di sincronizzazione, l'API ([`openapi.yaml`](../spec/openapi.yaml)) e gli scenari ([`scenarios.md`](../spec/scenarios.md)).
- Ogni server supera gli stessi test HTTP, [`spec/api-tests`](../spec/api-tests), eseguiti contro sé stesso.
- Ogni app testa gli scenari per le app A1–A12 con due dispositivi e un server in memoria, e in un test in più si confronta con un server reale.
- Ogni cartella ha il proprio workflow di GitHub Actions: i test, la build e il test con un server reale.

## Versioni

Le release sono taggate per data nel formato `YEAR.MONTH.N`, a partire da `2026.12.0`. Una correzione nello stesso mese incrementa N (`2026.12.1`); la prima release di un mese successivo riparte da 0 (`2027.01.0`). Ogni articolo del blog rimanda al tag del codice su cui si basa, così articolo e codice corrispondono sempre. [CHANGELOG.md](../CHANGELOG.md) elenca cosa ha cambiato ogni tag.

## Licenza

[MIT](../LICENSE)
