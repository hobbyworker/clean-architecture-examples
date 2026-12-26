# 整洁架构示例

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <b>简体中文</b> · <a href="README.zh-Hant.md">繁體中文</a></p>

同一个待办事项应用，用整洁架构（Clean Architecture）在二十三种技术栈上各实现了一遍：三个服务器，以及 iOS、macOS、Android、Windows 和 Linux 上的二十个应用。每个应用都把列表保存在设备本地的数据库里，离线也能使用，并且能与其中任意一个服务器同步，因此所有设备最终都会拥有相同的列表。技术栈各不相同，但行为、分层和各部分的名称都一样。

配套的博客系列文章有 22 种语言版本，按技术栈逐一讲解这些示例。系列从三篇讲解整洁架构本身的文章开始，第一篇是 [ToDo: Clean Architecture (1) 结构与术语](https://hobbyworker.me/zh-hans/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/)。该系列的全部文章都在 [Clean Architecture 分类](https://hobbyworker.me/zh-hans/categories/clean-architecture/)中。

## 示例展示了什么

- **由构建来保证的依赖规则。** 每个示例都把 Domain、Data 和 Presentation 放在各自独立的模块或项目中，服务器和 Linux 应用则用工具来检查。违反规则的代码无法通过构建。
- **离线优先的数据层。** 界面只读取设备上的数据库。修改先保存在那里，并标记为待同步（pending）；同步时把待同步的修改推送（push）到服务器，再拉取（pull）其他设备所做的修改。以服务器最后收到的修改为准。
- **处处相同的角色。** `TodoRepository`、`OfflineFirstTodoRepository`、`TodoMapper`、`AppContainer` 等，在 Swift、Kotlin、C#、Python、TypeScript 和 Java 中名称相同，职责也相同。
- **一次只换一个选择。** 两个只在一个选择上不同的示例（MVVM 还是 MV、Core Data 还是 SwiftData、Room 还是 SQLDelight、WinUI 3 还是 WPF、GTK 还是 Qt），能让人看清这个选择改变了什么、哪些保持不变。

## 分层

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

箭头表示“知道”
```

| 层 | 包含 | 知道哪些层 |
|---|---|---|
| Domain | 待办事项及其标题规则、仓储契约（端口）、用例 | 无 |
| Data | 实现该契约的仓储、作为数据源的设备数据库和服务器 API、映射器 | Domain |
| Presentation | 界面状态：`TodoListViewModel`（MVVM）、`TodoListModel`（MV）、`TodoListState` 和 `TodoListIntent`（MVI） | Domain |
| App | 组合根（`AppContainer`）和视图 | 全部 |

服务器也遵循同样的思路：待办事项、标题规则、用例 `AcceptChanges` 和 `GetChanges` 以及存储契约 `TodoStore` 位于领域层，基于 SQLite 的存储位于数据层，HTTP 路由则在最外层。

## 示例列表

| 文件夹 | 技术栈 | 数据库 |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | 服务器: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | 服务器: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | 服务器: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core（基于 SQLite） |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite（手写 SQL） |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core（基于 SQLite） |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite（手写 SQL） |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite（手写 SQL） |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy（基于 SQLite） |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite（手写 SQL） |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy（基于 SQLite） |

每个文件夹都能独立构建，也都有自己的 README，介绍该技术栈中的各个角色、值得注意之处、运行方法和测试。代码在各文件夹之间是有意重复的，这样只读一个文件夹就够了。

## 动手试试

1. 启动一个服务器。以 Python 服务器为例，使用 [mise](https://mise.jdx.dev/)：

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   TypeScript 和 Java 服务器的启动方式相同，提供的 API 也相同。
2. 运行一个应用。具体方法见该应用文件夹中的 README：iOS 和 macOS 用 Xcode，Android 用 Android Studio 或 Gradle，Windows 上用 .NET 10 SDK，Linux 上用 mise。
3. 让两个应用连接同一个服务器运行，例如 iOS 模拟器和 Android 模拟器，观察在一边做的修改如何同步到另一边。

## 规范与测试

- [`spec/`](../spec) 是所有示例都遵循的规范：应用、待办事项及其标题规则、用例、角色及其名称、分层、同步规则、API（[`openapi.yaml`](../spec/openapi.yaml)）以及场景（[`scenarios.md`](../spec/scenarios.md)）。
- 每个服务器都针对自身运行同一套 HTTP 测试 [`spec/api-tests`](../spec/api-tests)，并且全部通过。
- 每个应用都用两台设备和一个内存服务器测试应用场景 A1–A12，另有一个测试会连接真实的服务器。
- 每个文件夹都有自己的 GitHub Actions 工作流：测试、构建，以及针对真实服务器的测试。

## 版本

发布按日期打标签，格式为 `YEAR.MONTH.N`，从 `2026.12.0` 开始。同一个月内的修复使用下一个 N（`2026.12.1`）；之后月份的首次发布重新从 0 开始（`2027.01.0`）。每篇博客文章都链接到撰写时所依据的标签，因此文章与代码始终一致。各标签的变更见 [CHANGELOG.md](../CHANGELOG.md)。

## 许可证

[MIT](../LICENSE)
