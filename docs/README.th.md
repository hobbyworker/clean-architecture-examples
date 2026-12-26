# ตัวอย่าง Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <b>ไทย</b> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

แอป to-do ตัวเดียวกันที่สร้างตามแนวทาง Clean Architecture บน 23 สแต็ก ได้แก่ เซิร์ฟเวอร์ 3 ตัว และแอปอีก 20 ตัวสำหรับ iOS, macOS, Android, Windows และ Linux แต่ละแอปเก็บรายการไว้ในฐานข้อมูลบนอุปกรณ์ ใช้งานแบบออฟไลน์ได้ และซิงก์กับเซิร์ฟเวอร์ตัวไหนก็ได้ ทุกอุปกรณ์จึงมีรายการเดียวกันในที่สุด สแต็กต่างกันก็จริง แต่พฤติกรรม เลเยอร์ และชื่อของแต่ละส่วนเหมือนกันหมด

มีซีรีส์บทความบล็อกใน 18 ภาษาที่พาไล่ดูตัวอย่างทีละสแต็ก โดยเริ่มจากบทความ 3 ตอนที่ว่าด้วยตัว Clean Architecture เอง ตอนแรกคือ [ToDo: Clean Architecture (1) โครงสร้างและศัพท์](https://hobbyworker.me/th/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/) บทความทุกตอนในซีรีส์อยู่ใน[หมวดหมู่ Clean Architecture](https://hobbyworker.me/th/categories/clean-architecture/)

## สิ่งที่ตัวอย่างแสดงให้เห็น

- **Dependency Rule ที่บังคับด้วยการ build** ทุกตัวอย่างแยก Domain, Data และ Presentation ไว้คนละโมดูลหรือคนละโปรเจกต์ ส่วนเซิร์ฟเวอร์และแอปบน Linux ใช้เครื่องมือตรวจสอบ โค้ดที่ผิดกฎจะ build ไม่ผ่าน
- **Data layer แบบ offline-first** หน้าจออ่านแค่ฐานข้อมูลบนอุปกรณ์ การเปลี่ยนแปลงจะถูกบันทึกไว้ที่นั่นพร้อมทำเครื่องหมายว่ารอส่ง (pending) ตอนซิงก์จะ push การเปลี่ยนแปลงที่รอส่งขึ้นเซิร์ฟเวอร์ แล้ว pull สิ่งที่อุปกรณ์อื่นเปลี่ยนกลับมา การเปลี่ยนแปลงที่เซิร์ฟเวอร์ได้รับทีหลังสุดจะเป็นฝ่ายชนะ
- **บทบาทเดียวกันในทุกที่** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` และส่วนอื่น ๆ ใช้ชื่อเดียวกันและทำหน้าที่เดียวกันทั้งใน Swift, Kotlin, C#, Python, TypeScript และ Java
- **เปลี่ยนทีละอย่าง** ตัวอย่างสองตัวที่ต่างกันแค่ตัวเลือกเดียว (MVVM หรือ MV, Core Data หรือ SwiftData, Room หรือ SQLDelight, WinUI 3 หรือ WPF, GTK หรือ Qt) ทำให้เห็นว่าตัวเลือกนั้นเปลี่ยนอะไร และอะไรที่ยังเหมือนเดิม

## เลเยอร์

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

ลูกศรหมายถึง "รู้จัก"
```

| เลเยอร์ | สิ่งที่อยู่ข้างใน | รู้จัก |
|---|---|---|
| Domain | to-do และกฎของชื่อเรื่อง, contract ของ repository (port), use case | ไม่รู้จักเลเยอร์ใดเลย |
| Data | repository ที่ implement contract นั้น, ฐานข้อมูลบนอุปกรณ์และ API ของเซิร์ฟเวอร์ในฐานะ data source, mapper | Domain |
| Presentation | สถานะของหน้าจอ: `TodoListViewModel` (MVVM), `TodoListModel` (MV), `TodoListState` และ `TodoListIntent` (MVI) | Domain |
| App | composition root (`AppContainer`) และ view | ทุกเลเยอร์ |

เซิร์ฟเวอร์ก็ใช้แนวคิดเดียวกัน โดย domain มี to-do, กฎของชื่อเรื่อง, use case `AcceptChanges` และ `GetChanges` รวมถึง contract ของ store คือ `TodoStore` ส่วน data layer มี store ที่ใช้ SQLite และ HTTP route อยู่ด้านนอกสุด

## รายการตัวอย่าง

| โฟลเดอร์ | สแต็ก | ฐานข้อมูล |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | เซิร์ฟเวอร์: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | เซิร์ฟเวอร์: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | เซิร์ฟเวอร์: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core บน SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite แบบเขียน SQL เอง |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core บน SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite แบบเขียน SQL เอง |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite แบบเขียน SQL เอง |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy บน SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite แบบเขียน SQL เอง |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy บน SQLite |

แต่ละโฟลเดอร์ build ได้ด้วยตัวเองและมี README ของตัวเอง ซึ่งเล่าถึงบทบาทต่าง ๆ ในสแต็กนั้น จุดที่น่าสังเกต วิธีรัน และการทดสอบ โค้ดที่ซ้ำกันข้ามโฟลเดอร์นั้นตั้งใจให้ซ้ำ เพื่อให้อ่านแค่โฟลเดอร์เดียวก็พอ

## ลองใช้งาน

1. เริ่มเซิร์ฟเวอร์ เช่น เซิร์ฟเวอร์ Python ใช้ [mise](https://mise.jdx.dev/) ดังนี้

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   เซิร์ฟเวอร์ TypeScript และ Java ก็เริ่มด้วยวิธีเดียวกัน และตอบ API แบบเดียวกัน
2. รันแอป วิธีรันอยู่ใน README ของโฟลเดอร์นั้น คือ Xcode สำหรับ iOS และ macOS, Android Studio หรือ Gradle สำหรับ Android, .NET 10 SDK บน Windows และ mise บน Linux
3. รันแอปสองตัวกับเซิร์ฟเวอร์เดียวกัน เช่น iOS Simulator กับ Android Emulator แล้วดูการเปลี่ยนแปลงที่ทำในฝั่งหนึ่งไปปรากฏในอีกฝั่ง

## สเปกและการทดสอบ

- [`spec/`](../spec) คือสิ่งที่ทุกตัวอย่างยึดตาม ได้แก่ แอป, to-do และกฎของชื่อเรื่อง, use case, บทบาทและชื่อของบทบาท, เลเยอร์, กฎการซิงก์, API ([`openapi.yaml`](../spec/openapi.yaml)) และ scenario ([`scenarios.md`](../spec/scenarios.md))
- เซิร์ฟเวอร์ทุกตัวผ่านการทดสอบ HTTP ชุดเดียวกัน คือ [`spec/api-tests`](../spec/api-tests) ซึ่งรันกับตัวเซิร์ฟเวอร์เอง
- แอปทุกตัวทดสอบ scenario ของแอป A1–A12 ด้วยอุปกรณ์ 2 เครื่องกับเซิร์ฟเวอร์แบบ in-memory และมีการทดสอบอีกหนึ่งชุดที่ต่อกับเซิร์ฟเวอร์จริง
- ทุกโฟลเดอร์มี workflow ของ GitHub Actions เป็นของตัวเอง ทั้งการทดสอบ การ build และการทดสอบกับเซิร์ฟเวอร์จริง

## เวอร์ชัน

รีลีสจะติดแท็กตามวันที่ในรูปแบบ `YEAR.MONTH.N` โดยเริ่มที่ `2026.12.0` การแก้ไขในเดือนเดียวกันจะใช้ N ถัดไป (`2026.12.1`) ส่วนรีลีสแรกของเดือนถัด ๆ ไปจะกลับมาเริ่มที่ 0 (`2027.01.0`) บทความบล็อกแต่ละตอนลิงก์ไปที่แท็กที่ใช้ตอนเขียน บทความกับโค้ดจึงตรงกันเสมอ ส่วน [CHANGELOG.md](../CHANGELOG.md) บอกว่าแต่ละแท็กเปลี่ยนอะไรบ้าง

## สัญญาอนุญาต

[MIT](../LICENSE)
