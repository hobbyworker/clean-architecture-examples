# Ejemplos de Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <b>Español</b> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

La misma app de tareas, construida con Clean Architecture en veintitrés stacks: tres servidores y veinte apps para iOS, macOS, Android, Windows y Linux. Cada app guarda su lista en una base de datos del propio dispositivo, funciona sin conexión y se sincroniza con cualquiera de los servidores, de modo que todos los dispositivos acaban teniendo la misma lista. Los stacks cambian; el comportamiento, las capas y los nombres de las piezas, no.

Una serie de artículos del blog, en 18 idiomas, recorre los ejemplos stack a stack. Empieza con tres artículos sobre la propia Clean Architecture: [ToDo: Clean Architecture (1) Estructura y términos](https://hobbyworker.me/es/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Todos los artículos de la serie están en la [categoría Clean Architecture](https://hobbyworker.me/es/categories/clean-architecture/).

## Qué muestran los ejemplos

- **La regla de dependencia, garantizada por la compilación.** Todos los ejemplos ponen Domain, Data y Presentation en módulos o proyectos separados o, en el caso de los servidores y de las apps de Linux, comprueban esa separación con una herramienta. El código que incumple la regla no compila.
- **Una capa de datos offline-first.** La pantalla solo lee la base de datos del dispositivo. Cada cambio se guarda ahí y se marca como pendiente; la sincronización envía al servidor los cambios pendientes y descarga lo que han cambiado los demás dispositivos. Gana el último cambio que recibe el servidor.
- **Los mismos roles en todas partes.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` y los demás se llaman igual y hacen lo mismo en Swift, Kotlin, C#, Python, TypeScript y Java.
- **Una decisión cada vez.** Dos ejemplos que solo se diferencian en una decisión (MVVM o MV, Core Data o SwiftData, Room o SQLDelight, WinUI 3 o WPF, GTK o Qt) muestran qué cambia con esa decisión y qué se queda igual.

## Capas

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

una flecha significa "conoce"
```

| Capa | Contiene | Conoce |
|---|---|---|
| Domain | La tarea y la regla de su título, el contrato del repositorio (un puerto), los casos de uso | nada |
| Data | El repositorio que implementa el contrato, la base de datos del dispositivo y la API del servidor como fuentes de datos, los mappers | Domain |
| Presentation | El estado de la pantalla: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` y `TodoListIntent` (MVI) | Domain |
| App | El composition root (`AppContainer`) y las vistas | todas |

Los servidores siguen la misma idea: la tarea, la regla del título, los casos de uso `AcceptChanges` y `GetChanges` y el contrato de almacenamiento `TodoStore` en el dominio; el almacenamiento sobre SQLite en la capa de datos, y las rutas HTTP, fuera.

## Ejemplos

| Carpeta | Stack | Base de datos |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | Servidor: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | Servidor: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | Servidor: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite con SQL directo |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core con SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite con SQL directo |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite con SQL directo |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy con SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite con SQL directo |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy con SQLite |

Cada carpeta se compila por sí sola y tiene su propio README: los roles en ese stack, en qué merece la pena fijarse, cómo ejecutarlo y sus pruebas. El código se repite entre carpetas a propósito, para que baste con leer una sola.

## Pruébalo

1. Arranca un servidor. El de Python, con [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Los servidores de TypeScript y Java se arrancan igual y ofrecen la misma API.
2. Ejecuta una app. El README de su carpeta explica cómo: Xcode para iOS y macOS, Android Studio o Gradle para Android, el SDK de .NET 10 en Windows y mise en Linux.
3. Ejecuta dos apps contra el mismo servidor, por ejemplo en el simulador de iOS y en el emulador de Android, y observa cómo un cambio hecho en una llega a la otra.

## Especificación y pruebas

- [`spec/`](../spec) es lo que siguen todos los ejemplos: la app, la tarea y la regla de su título, los casos de uso, los roles y sus nombres, las capas, las reglas de sincronización, la API ([`openapi.yaml`](../spec/openapi.yaml)) y los escenarios ([`scenarios.md`](../spec/scenarios.md)).
- Cada servidor pasa las mismas pruebas HTTP, [`spec/api-tests`](../spec/api-tests), lanzadas contra él mismo.
- Cada app prueba los escenarios de app A1–A12 con dos dispositivos y un servidor en memoria, y en una prueba más se conecta a un servidor real.
- Cada carpeta tiene su propio flujo de trabajo de GitHub Actions: las pruebas, la compilación y la prueba contra un servidor real.

## Versiones

Las versiones se etiquetan por fecha con el formato `YEAR.MONTH.N`, empezando por `2026.12.0`. Una corrección dentro del mismo mes toma el siguiente N (`2026.12.1`); la primera versión de un mes posterior vuelve a empezar en 0 (`2027.01.0`). Cada artículo del blog enlaza a la etiqueta con la que se escribió, así que el artículo y el código siempre coinciden. [CHANGELOG.md](../CHANGELOG.md) recoge qué cambió en cada etiqueta.

## Licencia

[MIT](../LICENSE)
