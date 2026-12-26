# Exemplos de Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <b>Português (Portugal)</b> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

A mesma aplicação de tarefas, construída com Clean Architecture em vinte e três stacks: três servidores e vinte apps para iOS, macOS, Android, Windows e Linux. Cada app guarda a lista numa base de dados no próprio dispositivo, funciona sem ligação à rede e sincroniza-se com qualquer um dos servidores, pelo que todos os dispositivos acabam por ter a mesma lista. As stacks mudam; o comportamento, as camadas e os nomes das peças, não.

Uma série de artigos no blogue, em 18 línguas, percorre os exemplos, uma stack de cada vez. Começa com três artigos sobre a própria Clean Architecture: [ToDo: Clean Architecture (1) Estrutura e termos](https://hobbyworker.me/pt/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Todos os artigos da série estão na [categoria Clean Architecture](https://hobbyworker.me/pt/categories/clean-architecture/).

## O que os exemplos mostram

- **A regra de dependência, garantida pela compilação.** Todos os exemplos põem Domain, Data e Presentation em módulos ou projetos separados ou, nos servidores e nas apps para Linux, verificam essa separação com uma ferramenta. Código que viole a regra não compila.
- **Uma camada de dados offline-first.** O ecrã só lê a base de dados do dispositivo. Cada alteração é guardada aí e marcada como pendente; a sincronização envia as alterações pendentes para o servidor e vai buscar o que os outros dispositivos alteraram. Ganha a alteração que o servidor recebe em último lugar.
- **Os mesmos papéis em todo o lado.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` e os restantes têm os mesmos nomes e as mesmas funções em Swift, Kotlin, C#, Python, TypeScript e Java.
- **Uma escolha de cada vez.** Dois exemplos que diferem numa só escolha (MVVM ou MV, Core Data ou SwiftData, Room ou SQLDelight, WinUI 3 ou WPF, GTK ou Qt) mostram o que essa escolha muda e o que fica igual.

## Camadas

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

uma seta significa "conhece"
```

| Camada | Contém | Conhece |
|---|---|---|
| Domain | A tarefa e a regra do título, o contrato do repositório (uma porta), os casos de uso | nada |
| Data | O repositório que implementa o contrato, a base de dados do dispositivo e a API do servidor como fontes de dados, os mappers | Domain |
| Presentation | O estado do ecrã: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` e `TodoListIntent` (MVI) | Domain |
| App | O composition root (`AppContainer`) e as views | todas |

Os servidores seguem a mesma ideia: a tarefa, a regra do título, os casos de uso `AcceptChanges` e `GetChanges` e o contrato de armazenamento `TodoStore` no domínio; o armazenamento em SQLite na camada de dados; e as rotas HTTP por fora.

## Exemplos

| Pasta | Stack | Base de dados |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core com SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite com SQL puro |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core com SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite com SQL puro |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite com SQL puro |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy com SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite com SQL puro |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy com SQLite |

Cada pasta compila de forma independente e tem o seu próprio README: os papéis nessa stack, o que nela merece atenção, como pôr o exemplo a correr e os respetivos testes. O código repete-se de pasta para pasta de propósito, para que baste ler uma.

## Experimentar

1. Arranque um servidor. O de Python, com o [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Os servidores em TypeScript e Java arrancam da mesma forma e servem a mesma API.
2. Execute uma app. O README da respetiva pasta explica como: Xcode para iOS e macOS, Android Studio ou Gradle para Android, o SDK do .NET 10 no Windows e o mise no Linux.
3. Execute duas apps ligadas ao mesmo servidor, por exemplo no simulador de iOS e no emulador de Android, e veja uma alteração feita numa chegar à outra.

## Especificação e testes

- [`spec/`](../spec) é o que todos os exemplos seguem: a app, a tarefa e a regra do título, os casos de uso, os papéis e os respetivos nomes, as camadas, as regras de sincronização, a API ([`openapi.yaml`](../spec/openapi.yaml)) e os cenários ([`scenarios.md`](../spec/scenarios.md)).
- Cada servidor passa nos mesmos testes HTTP, [`spec/api-tests`](../spec/api-tests), executados contra o próprio servidor.
- Cada app testa os cenários de app A1–A12 com dois dispositivos e um servidor em memória e, num teste adicional, liga-se a um servidor real.
- Cada pasta tem o seu próprio workflow do GitHub Actions: os testes, a compilação e o teste com um servidor real.

## Versões

As versões são marcadas com tags por data, no formato `YEAR.MONTH.N`, a começar em `2026.12.0`. Uma correção no mesmo mês fica com o N seguinte (`2026.12.1`); a primeira versão de um mês posterior volta a começar em 0 (`2027.01.0`). Cada artigo do blogue tem uma ligação para a tag em que se baseia, pelo que o artigo e o código coincidem sempre. O [CHANGELOG.md](../CHANGELOG.md) indica o que mudou em cada tag.

## Licença

[MIT](../LICENSE)
