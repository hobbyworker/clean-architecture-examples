# Contoh Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <b>Bahasa Indonesia</b> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

Aplikasi to-do yang sama, dibuat dengan Clean Architecture dalam dua puluh tiga stack: tiga server dan dua puluh aplikasi untuk iOS, macOS, Android, Windows, dan Linux. Setiap aplikasi menyimpan daftarnya di database pada perangkat, tetap bisa dipakai saat offline, dan bisa disinkronkan dengan server mana pun, sehingga pada akhirnya semua perangkat punya daftar yang sama. Stack-nya berbeda-beda; perilaku, layer, dan nama komponennya tetap sama.

Serangkaian artikel blog dalam 18 bahasa membahas contoh-contoh ini satu per satu, per stack. Seri ini dibuka dengan tiga artikel tentang Clean Architecture itu sendiri: [ToDo: Clean Architecture (1) Struktur dan Istilah](https://hobbyworker.me/id/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). Semua artikel dalam seri ini ada di [kategori Clean Architecture](https://hobbyworker.me/id/categories/clean-architecture/).

## Apa yang ditunjukkan contoh ini

- **Aturan dependensi dijaga oleh build.** Setiap contoh memisahkan Domain, Data, dan Presentation ke dalam modul atau proyek tersendiri, atau, khusus untuk server dan aplikasi Linux, memeriksa pemisahan itu dengan sebuah alat. Kode yang melanggar aturan ini gagal di-build.
- **Layer data yang offline-first.** Layar hanya membaca database di perangkat. Perubahan disimpan di sana dan ditandai sebagai pending; sinkronisasi mengirim perubahan yang pending ke server dan mengambil perubahan dari perangkat lain. Yang menang adalah perubahan yang paling akhir diterima server.
- **Peran yang sama di mana pun.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer`, dan lainnya punya nama dan tanggung jawab yang sama di Swift, Kotlin, C#, Python, TypeScript, dan Java.
- **Hanya satu pilihan yang berbeda.** Dua contoh yang hanya berbeda pada satu pilihan (MVVM atau MV, Core Data atau SwiftData, Room atau SQLDelight, WinUI 3 atau WPF, GTK atau Qt) memperlihatkan apa yang diubah oleh pilihan itu dan apa yang tetap sama.

## Layer

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

panah berarti "tahu tentang"
```

| Layer | Berisi | Tahu tentang |
|---|---|---|
| Domain | To-do beserta aturan judulnya, kontrak repository (sebuah port), use case | tidak ada |
| Data | Repository yang mengimplementasikan kontrak, database perangkat dan API server sebagai data source, mapper | Domain |
| Presentation | State layar: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` dan `TodoListIntent` (MVI) | Domain |
| App | Composition root (`AppContainer`) dan view | semuanya |

Server mengikuti gagasan yang sama: to-do, aturan judul, use case `AcceptChanges` dan `GetChanges`, serta kontrak store `TodoStore` ada di domain; store berbasis SQLite ada di layer data; dan rute HTTP ada di luarnya.

## Contoh

| Folder | Stack | Database |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core dengan SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite dengan SQL mentah |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core dengan SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite dengan SQL mentah |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite dengan SQL mentah |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy dengan SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite dengan SQL mentah |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy dengan SQLite |

Setiap folder bisa di-build sendiri dan punya README sendiri: peran-peran di stack tersebut, hal yang patut diperhatikan, cara menjalankannya, dan tesnya. Kode sengaja diulang di setiap folder supaya cukup membaca satu folder saja.

## Coba sendiri

1. Jalankan sebuah server. Untuk server Python, gunakan [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   Server TypeScript dan Java dijalankan dengan cara yang sama dan menyediakan API yang sama.
2. Jalankan sebuah aplikasi. Caranya ada di README folder aplikasi tersebut: Xcode untuk iOS dan macOS, Android Studio atau Gradle untuk Android, .NET 10 SDK di Windows, dan mise di Linux.
3. Jalankan dua aplikasi yang terhubung ke server yang sama, misalnya di simulator iOS dan emulator Android, lalu lihat perubahan yang dibuat di satu aplikasi sampai ke aplikasi lainnya.

## Spesifikasi dan tes

- [`spec/`](../spec) adalah acuan yang diikuti semua contoh: aplikasinya, to-do dan aturan judulnya, use case, peran beserta namanya, layer, aturan sinkronisasi, API ([`openapi.yaml`](../spec/openapi.yaml)), dan skenario ([`scenarios.md`](../spec/scenarios.md)).
- Setiap server lolos tes HTTP yang sama, [`spec/api-tests`](../spec/api-tests), yang dijalankan terhadap server itu sendiri.
- Setiap aplikasi menguji skenario aplikasi A1–A12 dengan dua perangkat dan server in-memory, lalu terhubung ke server sungguhan dalam satu tes tambahan.
- Setiap folder punya workflow GitHub Actions sendiri: tes, build, dan tes terhadap server sungguhan.

## Versi

Rilis diberi tag berdasarkan tanggal dengan format `YEAR.MONTH.N`, dimulai dari `2026.12.0`. Perbaikan di bulan yang sama memakai N berikutnya (`2026.12.1`); rilis pertama di bulan yang lebih baru kembali dimulai dari 0 (`2027.01.0`). Setiap artikel blog menautkan ke tag yang menjadi dasar penulisannya, sehingga artikel dan kodenya selalu cocok. [CHANGELOG.md](../CHANGELOG.md) mencatat apa saja yang berubah di setiap tag.

## Lisensi

[MIT](../LICENSE)
