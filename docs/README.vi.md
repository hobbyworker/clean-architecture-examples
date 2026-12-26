# Ví dụ Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <b>Tiếng Việt</b> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

Cùng một ứng dụng to-do, được xây dựng theo Clean Architecture trên 23 stack công nghệ: ba máy chủ và 20 ứng dụng cho iOS, macOS, Android, Windows và Linux. Mỗi ứng dụng lưu danh sách trong cơ sở dữ liệu ngay trên thiết bị, vẫn chạy được khi offline và đồng bộ được với bất kỳ máy chủ nào, nhờ vậy cuối cùng mọi thiết bị đều có cùng một danh sách. Stack thì khác nhau, nhưng hành vi, các tầng và tên gọi của các thành phần thì không.

Một series bài viết trên blog, viết bằng 22 ngôn ngữ, lần lượt giới thiệu các ví dụ theo từng stack. Series mở đầu bằng ba bài về chính Clean Architecture, bắt đầu từ [ToDo: Clean Architecture (1) Cấu Trúc và Thuật Ngữ](https://hobbyworker.me/vi/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Mọi bài trong series đều nằm trong [chuyên mục Clean Architecture](https://hobbyworker.me/vi/categories/clean-architecture/).

## Những gì các ví dụ thể hiện

- **Quy tắc phụ thuộc được giữ vững nhờ build.** Mọi ví dụ đều đặt Domain, Data và Presentation vào các module hoặc project riêng biệt, còn ở các máy chủ và ứng dụng Linux thì được kiểm tra bằng công cụ. Code vi phạm quy tắc sẽ không build được.
- **Tầng dữ liệu offline-first.** Màn hình chỉ đọc cơ sở dữ liệu trên thiết bị. Mỗi thay đổi được lưu vào đó và đánh dấu là đang chờ (pending); khi đồng bộ, các thay đổi đang chờ được đẩy (push) lên máy chủ, còn những gì thiết bị khác đã thay đổi được kéo (pull) về. Thay đổi nào máy chủ nhận sau cùng thì thắng.
- **Cùng vai trò ở mọi nơi.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` và các thành phần còn lại có cùng tên và cùng nhiệm vụ trong Swift, Kotlin, C#, Python, TypeScript và Java.
- **Mỗi lần chỉ khác một lựa chọn.** Hai ví dụ chỉ khác nhau ở một lựa chọn (MVVM hay MV, Core Data hay SwiftData, Room hay SQLDelight, WinUI 3 hay WPF, GTK hay Qt) cho thấy lựa chọn đó thay đổi những gì và những gì vẫn giữ nguyên.

## Các tầng

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

mũi tên nghĩa là "biết đến"
```

| Tầng | Chứa gì | Biết đến |
|---|---|---|
| Domain | To-do và quy tắc tiêu đề, contract của repository (một port), các use case | không tầng nào |
| Data | Repository triển khai contract đó, cơ sở dữ liệu trên thiết bị và API của máy chủ đóng vai trò data source, các mapper | Domain |
| Presentation | Trạng thái màn hình: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` và `TodoListIntent` (MVI) | Domain |
| App | Composition root (`AppContainer`) và các view | tất cả |

Các máy chủ cũng theo cùng ý tưởng: to-do, quy tắc tiêu đề, các use case `AcceptChanges` và `GetChanges` cùng contract của store là `TodoStore` nằm ở domain; store dùng SQLite nằm ở tầng data; còn các route HTTP nằm ở bên ngoài.

## Danh sách ví dụ

| Thư mục | Stack | Cơ sở dữ liệu |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | Máy chủ: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | Máy chủ: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | Máy chủ: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core với SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite với SQL thuần |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core với SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite với SQL thuần |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite với SQL thuần |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy với SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite với SQL thuần |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy với SQLite |

Mỗi thư mục build độc lập và có README riêng, trình bày các vai trò trong stack đó, những điểm đáng chú ý, cách chạy và các bài test. Code được cố ý lặp lại giữa các thư mục để chỉ cần đọc một thư mục là đủ.

## Chạy thử

1. Khởi động một máy chủ. Với máy chủ Python, dùng [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Máy chủ TypeScript và Java cũng khởi động theo cách tương tự và cung cấp cùng một API.
2. Chạy một ứng dụng. README trong thư mục của ứng dụng đó có hướng dẫn cách chạy: Xcode cho iOS và macOS, Android Studio hoặc Gradle cho Android, .NET 10 SDK trên Windows, mise trên Linux.
3. Chạy hai ứng dụng với cùng một máy chủ, chẳng hạn iOS Simulator và Android Emulator, rồi xem thay đổi trên ứng dụng này đến được ứng dụng kia.

## Đặc tả và kiểm thử

- [`spec/`](../spec) là phần mà mọi ví dụ đều tuân theo: ứng dụng, to-do và quy tắc tiêu đề, các use case, các vai trò và tên của chúng, các tầng, quy tắc đồng bộ, API ([`openapi.yaml`](../spec/openapi.yaml)) và các kịch bản ([`scenarios.md`](../spec/scenarios.md)).
- Mọi máy chủ đều vượt qua cùng một bộ test HTTP, [`spec/api-tests`](../spec/api-tests), được chạy với chính máy chủ đó.
- Mọi ứng dụng đều kiểm thử các kịch bản ứng dụng A1–A12 với hai thiết bị và một máy chủ in-memory, cộng thêm một bài test chạy với máy chủ thật.
- Mỗi thư mục có workflow GitHub Actions riêng: test, build và test với máy chủ thật.

## Phiên bản

Các bản phát hành được gắn tag theo ngày dưới dạng `YEAR.MONTH.N`, bắt đầu từ `2026.12.0`. Bản sửa lỗi trong cùng tháng dùng N tiếp theo (`2026.12.1`); bản phát hành đầu tiên của một tháng sau đó lại bắt đầu từ 0 (`2027.01.0`). Mỗi bài blog liên kết đến tag mà bài đó được viết dựa trên, nên bài viết và code luôn khớp nhau. [CHANGELOG.md](../CHANGELOG.md) liệt kê những thay đổi của từng tag.

## Giấy phép

[MIT](../LICENSE)
