# 整潔架構範例

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <b>繁體中文</b></p>

同一個待辦事項 App，以整潔架構（Clean Architecture）在二十三種技術堆疊上各實作一次：三個伺服器，以及 iOS、macOS、Android、Windows 和 Linux 上的二十個 App。每個 App 都把清單存在裝置上的資料庫裡，離線也能使用，並可與任何一個伺服器同步，所以所有裝置最後都會有相同的清單。技術堆疊各不相同，但行為、分層和各部分的名稱都一樣。

搭配的部落格系列文章共有 18 種語言版本，一次介紹一個技術堆疊的範例。系列從三篇談整潔架構本身的文章開始，第一篇是 [ToDo: Clean Architecture (1) 結構與術語](https://hobbyworker.me/zh-hant/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/)。系列的所有文章都在 [Clean Architecture 分類](https://hobbyworker.me/zh-hant/categories/clean-architecture/)中。

## 範例展示了什麼

- **由建置來守住的依賴規則。** 每個範例都把 Domain、Data 和 Presentation 放在各自獨立的模組或專案中，伺服器和 Linux App 則用工具檢查。違反規則的程式碼無法建置。
- **離線優先的資料層。** 畫面只讀取裝置上的資料庫。變更會先存進那裡，並標記為待同步（pending）；同步時把待同步的變更推送（push）到伺服器，再拉取（pull）其他裝置所做的變更。以伺服器最後收到的變更為準。
- **處處相同的角色。** `TodoRepository`、`OfflineFirstTodoRepository`、`TodoMapper`、`AppContainer` 等，在 Swift、Kotlin、C#、Python、TypeScript 和 Java 中都有相同的名稱與職責。
- **一次只換一個選擇。** 只差一個選擇的兩個範例（MVVM 或 MV、Core Data 或 SwiftData、Room 或 SQLDelight、WinUI 3 或 WPF、GTK 或 Qt），能讓人看出這個選擇改變了什麼、又有什麼維持不變。

## 分層

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

箭頭表示「知道」
```

| 層 | 包含 | 知道哪些層 |
|---|---|---|
| Domain | 待辦事項及其標題規則、Repository 契約（Port）、使用案例 | 無 |
| Data | 實作該契約的 Repository、作為資料來源的裝置資料庫與伺服器 API、Mapper | Domain |
| Presentation | 畫面狀態：`TodoListViewModel`（MVVM）、`TodoListModel`（MV）、`TodoListState` 與 `TodoListIntent`（MVI） | Domain |
| App | Composition Root（`AppContainer`）與 View | 全部 |

伺服器也採用同樣的思路：待辦事項、標題規則、使用案例 `AcceptChanges` 與 `GetChanges`，以及 Store 契約 `TodoStore` 都在領域層；以 SQLite 實作的 Store 在資料層；HTTP 路由則在最外層。

## 範例列表

| 資料夾 | 技術堆疊 | 資料庫 |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | 伺服器: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | 伺服器: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | 伺服器: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core（使用 SQLite） |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite（手寫 SQL） |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core（使用 SQLite） |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite（手寫 SQL） |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite（手寫 SQL） |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy（使用 SQLite） |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite（手寫 SQL） |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy（使用 SQLite） |

每個資料夾都能獨立建置，也各有自己的 README，說明該技術堆疊中的各個角色、值得留意的地方、執行方式和測試。程式碼刻意在各資料夾之間重複，這樣只讀一個資料夾就夠了。

## 動手試試

1. 啟動一個伺服器。以 Python 伺服器為例，使用 [mise](https://mise.jdx.dev/)：

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   TypeScript 和 Java 伺服器的啟動方式相同，回應的 API 也相同。
2. 執行一個 App。做法寫在該資料夾的 README 中：iOS 和 macOS 用 Xcode，Android 用 Android Studio 或 Gradle，Windows 上則用 .NET 10 SDK，Linux 上用 mise。
3. 讓兩個 App 連到同一個伺服器執行，例如 iOS 模擬器和 Android 模擬器，看看在一邊做的變更如何傳到另一邊。

## 規格與測試

- [`spec/`](../spec) 是所有範例都遵循的規格：App、待辦事項及其標題規則、使用案例、角色及其名稱、分層、同步規則、API（[`openapi.yaml`](../spec/openapi.yaml)）以及情境（[`scenarios.md`](../spec/scenarios.md)）。
- 每個伺服器都會對自己執行同一套 HTTP 測試 [`spec/api-tests`](../spec/api-tests)，並全數通過。
- 每個 App 都用兩台裝置和一個記憶體內伺服器測試 App 情境 A1–A12，另有一個測試會連上真正的伺服器。
- 每個資料夾都有自己的 GitHub Actions 工作流程：測試、建置，以及對真正伺服器的測試。

## 版本

發行版本依日期加上 `YEAR.MONTH.N` 格式的標籤，從 `2026.12.0` 開始。同一個月內的修正使用下一個 N（`2026.12.1`）；之後月份的第一個發行版本重新從 0 開始（`2027.01.0`）。每篇部落格文章都連結到撰寫時所依據的標籤，因此文章與程式碼始終一致。各標籤的變更內容列在 [CHANGELOG.md](../CHANGELOG.md)。

## 授權

[MIT](../LICENSE)
