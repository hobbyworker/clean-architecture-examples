# 클린 아키텍처 예제

<p><a href="../README.md">English</a> · <b>한국어</b> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

같은 할 일 앱을 클린 아키텍처로 스물세 가지 스택에서 만들었습니다. 서버 세 개와 iOS·macOS·Android·Windows·Linux 앱 스무 개입니다. 각 앱은 목록을 기기 안의 데이터베이스에 저장해 오프라인에서도 동작하고, 어느 서버와도 동기화되므로 결국 모든 기기가 같은 목록을 갖게 됩니다. 스택은 서로 달라도 동작과 레이어, 각 부분의 이름은 같습니다.

18개 언어로 쓴 블로그 글 시리즈에서 예제를 스택별로 하나씩 살펴봅니다. 시리즈는 클린 아키텍처 자체를 다루는 세 편으로 시작하며, 첫 편은 [ToDo: Clean Architecture (1) 구조와 용어](https://hobbyworker.me/ko/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/)입니다. 시리즈의 글은 모두 [Clean Architecture 카테고리](https://hobbyworker.me/ko/categories/clean-architecture/)에 있습니다.

## 예제가 보여 주는 것

- **빌드가 지키는 의존 규칙.** 모든 예제가 Domain, Data, Presentation을 서로 다른 모듈이나 프로젝트로 나누고, 서버와 Linux 앱에서는 도구로 검사합니다. 규칙을 어기는 코드는 빌드되지 않습니다.
- **오프라인 우선 데이터 레이어.** 화면은 기기 안의 데이터베이스만 읽습니다. 변경은 그곳에 저장되면서 전송 대기(pending)로 표시되고, 동기화는 전송 대기 중인 변경을 서버로 보내고(push) 다른 기기에서 바뀐 내용을 받아옵니다(pull). 서버가 마지막에 받은 변경이 이깁니다.
- **어디서나 같은 역할.** `TodoRepository`, `OfflineFirstTodoRepository`, `TodoMapper`, `AppContainer` 등은 Swift, Kotlin, C#, Python, TypeScript, Java 어디서나 같은 이름으로 같은 일을 합니다.
- **선택은 한 번에 하나씩.** 선택 하나만 다른 두 예제(MVVM 또는 MV, Core Data 또는 SwiftData, Room 또는 SQLDelight, WinUI 3 또는 WPF, GTK 또는 Qt)를 보면, 그 선택으로 무엇이 바뀌고 무엇이 그대로인지 알 수 있습니다.

## 레이어

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

화살표는 "~를 안다"는 뜻
```

| 레이어 | 담는 것 | 아는 것 |
|---|---|---|
| Domain | 할 일과 제목 규칙, 저장소 계약(포트), 유스케이스 | 없음 |
| Data | 계약을 구현한 저장소, 데이터 소스 역할을 하는 기기 데이터베이스와 서버 API, 매퍼 | Domain |
| Presentation | 화면 상태: `TodoListViewModel`(MVVM), `TodoListModel`(MV), `TodoListState`와 `TodoListIntent`(MVI) | Domain |
| App | 조립하는 곳(`AppContainer`)과 화면 | 전부 |

서버도 같은 방식으로 나뉩니다. 할 일, 제목 규칙, 유스케이스 `AcceptChanges`와 `GetChanges`, 저장소 계약 `TodoStore`는 도메인에, SQLite로 만든 저장소는 데이터 레이어에, HTTP 라우트는 그 바깥에 있습니다.

## 예제 목록

| 폴더 | 스택 | 데이터베이스 |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | 서버: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | 서버: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | 서버: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | SQLite를 쓰는 EF Core |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQL을 직접 쓰는 SQLite |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | SQLite를 쓰는 EF Core |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQL을 직접 쓰는 SQLite |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQL을 직접 쓰는 SQLite |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLite를 쓰는 SQLAlchemy |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQL을 직접 쓰는 SQLite |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLite를 쓰는 SQLAlchemy |

폴더마다 따로 빌드되고 README도 따로 있습니다. README에는 그 스택에서의 역할, 눈여겨볼 점, 실행 방법, 테스트를 적어 두었습니다. 폴더 하나만 읽으면 되도록 코드는 일부러 폴더마다 중복해 두었습니다.

## 실행해 보기

1. 서버를 하나 띄웁니다. Python 서버라면 [mise](https://mise.jdx.dev/)로 다음과 같이 합니다.

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   TypeScript 서버와 Java 서버도 같은 방법으로 띄우며, 같은 API로 응답합니다.
2. 앱을 실행합니다. 방법은 그 앱 폴더의 README에 있습니다. iOS와 macOS는 Xcode, Android는 Android Studio나 Gradle, Windows는 .NET 10 SDK, Linux는 mise를 씁니다.
3. 같은 서버에 앱 두 개를 붙여 실행합니다. 예를 들어 iOS 시뮬레이터와 Android 에뮬레이터에서 실행하고, 한쪽에서 바꾼 내용이 다른 쪽에 반영되는 것을 확인합니다.

## 명세와 테스트

- [`spec/`](../spec)은 모든 예제가 따르는 명세입니다. 앱, 할 일과 제목 규칙, 유스케이스, 역할과 그 이름, 레이어, 동기화 규칙, API([`openapi.yaml`](../spec/openapi.yaml)), 시나리오([`scenarios.md`](../spec/scenarios.md))를 정합니다.
- 모든 서버는 같은 HTTP 테스트 [`spec/api-tests`](../spec/api-tests)를 자기 자신을 대상으로 실행해 통과합니다.
- 모든 앱은 기기 두 대와 인메모리 서버로 앱 시나리오 A1–A12를 테스트하고, 테스트 하나를 더 두어 실제 서버와도 연결해 봅니다.
- 폴더마다 GitHub Actions 워크플로가 따로 있어 테스트, 빌드, 실제 서버를 상대로 한 테스트를 실행합니다.

## 버전

릴리스에는 날짜에 따라 `YEAR.MONTH.N` 형식의 태그를 붙이며, `2026.12.0`부터 시작합니다. 같은 달 안의 수정은 다음 N을 쓰고(`2026.12.1`), 그 뒤 달의 첫 릴리스는 다시 0부터 시작합니다(`2027.01.0`). 블로그 글마다 그 글을 쓸 때 기준으로 삼은 태그에 링크하므로 글과 코드가 언제나 일치합니다. 태그마다 바뀐 내용은 [CHANGELOG.md](../CHANGELOG.md)에 있습니다.

## 라이선스

[MIT](../LICENSE)
