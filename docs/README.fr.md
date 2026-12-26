# Exemples de Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <b>Français</b> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

La même application de liste de tâches, construite en Clean Architecture sur vingt-trois stacks : trois serveurs et vingt applications pour iOS, macOS, Android, Windows et Linux. Chaque application garde sa liste dans une base de données sur l'appareil, fonctionne hors ligne et se synchronise avec n'importe lequel des serveurs, si bien que tous les appareils finissent par avoir la même liste. Les stacks diffèrent ; le comportement, les couches et les noms des composants, eux, restent les mêmes.

Une série d'articles de blog, en 18 langues, passe en revue les exemples stack par stack. Elle commence par trois articles sur la Clean Architecture elle-même : [ToDo: Clean Architecture (1) La structure et le vocabulaire](https://hobbyworker.me/fr/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Tous les articles de la série se trouvent dans la [catégorie Clean Architecture](https://hobbyworker.me/fr/categories/clean-architecture/).

## Ce que montrent les exemples

- **La règle de dépendance, garantie par le build.** Chaque exemple place Domain, Data et Presentation dans des modules ou des projets séparés ou, côté serveurs et dans les applications Linux, les vérifie avec un outil. Un code qui enfreint la règle fait échouer le build.
- **Une couche de données offline-first.** L'écran ne lit que la base de données de l'appareil. Une modification y est enregistrée et marquée comme en attente ; une synchronisation envoie les modifications en attente au serveur et récupère ce que les autres appareils ont modifié. C'est la modification que le serveur reçoit en dernier qui l'emporte.
- **Les mêmes rôles partout.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` et les autres portent les mêmes noms et ont les mêmes responsabilités en Swift, Kotlin, C#, Python, TypeScript et Java.
- **Un seul choix à la fois.** Deux exemples qui ne diffèrent que par un choix (MVVM ou MV, Core Data ou SwiftData, Room ou SQLDelight, WinUI 3 ou WPF, GTK ou Qt) montrent ce que ce choix change et ce qui reste identique.

## Couches

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

une flèche signifie « connaît »
```

| Couche | Contient | Connaît |
|---|---|---|
| Domain | La tâche et la règle de son titre, le contrat du repository (un port), les cas d'utilisation | rien |
| Data | Le repository qui implémente le contrat, la base de données de l'appareil et l'API du serveur comme sources de données, les mappers | Domain |
| Presentation | L'état de l'écran : `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` et `TodoListIntent` (MVI) | Domain |
| App | Le composition root (`AppContainer`) et les vues | toutes |

Les serveurs reposent sur la même idée : la tâche, la règle du titre, les cas d'utilisation `AcceptChanges` et `GetChanges` et le contrat de stockage `TodoStore` dans le domaine, le stockage sur SQLite dans la couche de données, et les routes HTTP à l'extérieur.

## Exemples

| Dossier | Stack | Base de données |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | Serveur : Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | Serveur : TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | Serveur : Java, Spring Boot | SQLite |
| [`ios-swiftui-mvvm-coredata`](../ios-swiftui-mvvm-coredata) | iOS : SwiftUI (MVVM) | Core Data |
| [`ios-swiftui-mv-coredata`](../ios-swiftui-mv-coredata) | iOS : SwiftUI (MV) | Core Data |
| [`ios-swiftui-mvvm-swiftdata`](../ios-swiftui-mvvm-swiftdata) | iOS : SwiftUI (MVVM) | SwiftData |
| [`ios-swiftui-mv-swiftdata`](../ios-swiftui-mv-swiftdata) | iOS : SwiftUI (MV) | SwiftData |
| [`macos-swiftui-mvvm-coredata`](../macos-swiftui-mvvm-coredata) | macOS : SwiftUI (MVVM) | Core Data |
| [`macos-swiftui-mv-coredata`](../macos-swiftui-mv-coredata) | macOS : SwiftUI (MV) | Core Data |
| [`macos-swiftui-mvvm-swiftdata`](../macos-swiftui-mvvm-swiftdata) | macOS : SwiftUI (MVVM) | SwiftData |
| [`macos-swiftui-mv-swiftdata`](../macos-swiftui-mv-swiftdata) | macOS : SwiftUI (MV) | SwiftData |
| [`android-compose-mvvm-room`](../android-compose-mvvm-room) | Android : Jetpack Compose (MVVM) | Room |
| [`android-compose-mvi-room`](../android-compose-mvi-room) | Android : Jetpack Compose (MVI) | Room |
| [`android-compose-mvvm-sqldelight`](../android-compose-mvvm-sqldelight) | Android : Jetpack Compose (MVVM) | SQLDelight |
| [`android-compose-mvi-sqldelight`](../android-compose-mvi-sqldelight) | Android : Jetpack Compose (MVI) | SQLDelight |
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows : WinUI 3 (MVVM) | EF Core avec SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows : WinUI 3 (MVVM) | SQLite avec du SQL brut |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows : WPF (MVVM) | EF Core avec SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows : WPF (MVVM) | SQLite avec du SQL brut |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux : Python, GTK 4 (MVVM) | SQLite avec du SQL brut |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux : Python, GTK 4 (MVVM) | SQLAlchemy avec SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux : Python, Qt 6 (MVVM) | SQLite avec du SQL brut |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux : Python, Qt 6 (MVVM) | SQLAlchemy avec SQLite |

Chaque dossier se construit de façon autonome et a son propre README : les rôles dans cette stack, ce qu'il faut y remarquer, comment le lancer et ses tests. Le code est volontairement répété d'un dossier à l'autre, pour qu'il suffise d'en lire un seul.

## Essayer

1. Démarrez un serveur. Celui en Python, avec [mise](https://mise.jdx.dev/) :

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Les serveurs TypeScript et Java se lancent de la même façon et exposent la même API.
2. Lancez une application. Le README de son dossier explique comment : Xcode pour iOS et macOS, Android Studio ou Gradle pour Android, le SDK .NET 10 sous Windows, mise sous Linux.
3. Lancez deux applications connectées au même serveur, par exemple dans le simulateur iOS et l'émulateur Android, et regardez une modification faite dans l'une arriver dans l'autre.

## Spécification et tests

- [`spec/`](../spec) est ce que suit chaque exemple : l'application, la tâche et la règle de son titre, les cas d'utilisation, les rôles et leurs noms, les couches, les règles de synchronisation, l'API ([`openapi.yaml`](../spec/openapi.yaml)) et les scénarios ([`scenarios.md`](../spec/scenarios.md)).
- Chaque serveur passe les mêmes tests HTTP, [`spec/api-tests`](../spec/api-tests), exécutés contre lui-même.
- Chaque application teste les scénarios d'application A1–A12 avec deux appareils et un serveur en mémoire, et se confronte à un vrai serveur dans un test supplémentaire.
- Chaque dossier a son propre workflow GitHub Actions : les tests, le build et le test avec un vrai serveur.

## Versions

Les versions sont taguées par date au format `YEAR.MONTH.N`, à partir de `2026.12.0`. Un correctif dans le même mois prend le N suivant (`2026.12.1`) ; la première version d'un mois ultérieur repart de 0 (`2027.01.0`). Chaque article du blog renvoie au tag pour lequel il a été écrit, si bien que l'article et le code correspondent toujours. [CHANGELOG.md](../CHANGELOG.md) indique ce que chaque tag a changé.

## Licence

[MIT](../LICENSE)
