# Exemplos de Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <b>Português (Brasil)</b> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

O mesmo app de tarefas, construído com Clean Architecture em vinte e três stacks: três servidores e vinte apps para iOS, macOS, Android, Windows e Linux. Cada app guarda a lista em um banco de dados no próprio dispositivo, funciona offline e sincroniza com qualquer um dos servidores, então todos os dispositivos ficam com a mesma lista. As stacks mudam; o comportamento, as camadas e os nomes das partes, não.

Uma série de posts no blog, em 22 idiomas, percorre os exemplos uma stack por vez. Ela começa com três posts sobre a Clean Architecture em si: [ToDo: Clean Architecture (1) Estrutura e termos](https://hobbyworker.me/pt-br/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Todos os posts da série estão na [categoria Clean Architecture](https://hobbyworker.me/pt-br/categories/clean-architecture/).

## O que os exemplos mostram

- **A regra de dependência, garantida pelo build.** Todos os exemplos colocam Domain, Data e Presentation em módulos ou projetos separados ou, nos servidores e nos apps para Linux, verificam essa separação com uma ferramenta. Código que quebra a regra não compila.
- **Uma camada de dados offline-first.** A tela lê só o banco de dados do dispositivo. Uma alteração é salva ali e marcada como pendente; a sincronização envia as alterações pendentes para o servidor e traz o que os outros dispositivos mudaram. Vence a alteração que o servidor recebe por último.
- **Os mesmos papéis em todo lugar.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` e os demais têm os mesmos nomes e as mesmas responsabilidades em Swift, Kotlin, C#, Python, TypeScript e Java.
- **Uma escolha por vez.** Dois exemplos que diferem em uma única escolha (MVVM ou MV, Core Data ou SwiftData, Room ou SQLDelight, WinUI 3 ou WPF, GTK ou Qt) mostram o que essa escolha muda e o que continua igual.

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
| Data | O repositório que implementa o contrato, o banco de dados do dispositivo e a API do servidor como fontes de dados, os mappers | Domain |
| Presentation | O estado da tela: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` e `TodoListIntent` (MVI) | Domain |
| App | O composition root (`AppContainer`) e as views | todas |

Os servidores seguem a mesma ideia: a tarefa, a regra do título, os casos de uso `AcceptChanges` e `GetChanges` e o contrato de armazenamento `TodoStore` ficam no domínio; o armazenamento em SQLite, na camada de dados; e as rotas HTTP, do lado de fora.

## Exemplos

| Pasta | Stack | Banco de dados |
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

Cada pasta compila sozinha e tem seu próprio README: os papéis naquela stack, o que vale a pena notar nela, como rodar o exemplo e os testes. O código se repete entre as pastas de propósito, para que baste ler uma pasta.

## Experimente

1. Suba um servidor. O de Python, com o [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Os servidores em TypeScript e Java sobem do mesmo jeito e expõem a mesma API.
2. Rode um app. O README da pasta dele explica como: Xcode para iOS e macOS, Android Studio ou Gradle para Android, o SDK do .NET 10 no Windows e o mise no Linux.
3. Rode dois apps apontando para o mesmo servidor, por exemplo no simulador do iOS e no emulador do Android, e veja uma alteração feita em um chegar ao outro.

## Especificação e testes

- [`spec/`](../spec) é o que todos os exemplos seguem: o app, a tarefa e a regra do título, os casos de uso, os papéis e seus nomes, as camadas, as regras de sincronização, a API ([`openapi.yaml`](../spec/openapi.yaml)) e os cenários ([`scenarios.md`](../spec/scenarios.md)).
- Todo servidor passa nos mesmos testes HTTP, [`spec/api-tests`](../spec/api-tests), rodados contra ele mesmo.
- Todo app testa os cenários de app A1–A12 com dois dispositivos e um servidor em memória, e em mais um teste se conecta a um servidor de verdade.
- Cada pasta tem seu próprio workflow do GitHub Actions: os testes, o build e o teste com um servidor de verdade.

## Versões

As versões são marcadas com tags por data no formato `YEAR.MONTH.N`, começando em `2026.12.0`. Uma correção no mesmo mês usa o próximo N (`2026.12.1`); a primeira versão de um mês posterior volta a começar do 0 (`2027.01.0`). Cada post do blog aponta para a tag em que se baseia, então o post e o código sempre batem. O [CHANGELOG.md](../CHANGELOG.md) lista o que mudou em cada tag.

## Licença

[MIT](../LICENSE)
