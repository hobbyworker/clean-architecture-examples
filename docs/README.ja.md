# クリーンアーキテクチャのサンプル

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.ar.md">العربية</a> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <b>日本語</b> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

同じ ToDo アプリを、クリーンアーキテクチャで 23 種類の技術スタックに実装しました。サーバーが 3 つ、iOS・macOS・Android・Windows・Linux 向けのアプリが 20 個です。各アプリは ToDo リストを端末内のデータベースに保存するのでオフラインでも使え、どのサーバーとも同期できるため、最終的にはすべての端末が同じリストになります。スタックは違っても、振る舞い、レイヤー、各部分の名前は変わりません。

このサンプルを 1 スタックずつ解説するブログ記事のシリーズがあり、22 言語で読めます。シリーズはクリーンアーキテクチャそのものを扱う 3 本の記事から始まり、1 本目は [ToDo: Clean Architecture (1) 構造と用語](https://hobbyworker.me/ja/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/) です。シリーズの記事はすべて [Clean Architecture カテゴリ](https://hobbyworker.me/ja/categories/clean-architecture/) にあります。

## サンプルが示すこと

- **ビルドで守る依存性のルール。** どのサンプルも Domain、Data、Presentation を別々のモジュールやプロジェクトに分けており、サーバーと Linux アプリではツールで検査しています。ルールに違反するコードはビルドが通りません。
- **オフラインファーストのデータレイヤー。** 画面が読むのは端末内のデータベースだけです。変更はまずそこに保存され、送信待ち (pending) の印が付きます。同期では、送信待ちの変更をサーバーに送り (push)、ほかの端末で行われた変更を取り込みます (pull)。サーバーが最後に受け取った変更が優先されます。
- **どこでも同じ役割。** `TodoRepository`、`OfflineFirstTodoRepository`、`TodoMapper`、`AppContainer` などは、Swift、Kotlin、C#、Python、TypeScript、Java のどれでも同じ名前で、同じ仕事をします。
- **一度に変えるのは 1 つだけ。** 1 つの選択だけが異なる 2 つのサンプル (MVVM か MV か、Core Data か SwiftData か、Room か SQLDelight か、WinUI 3 か WPF か、GTK か Qt か) を見比べると、その選択で何が変わり、何が変わらないのかがわかります。

## レイヤー

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

矢印は「〜を知っている」という意味
```

| レイヤー | 含むもの | 知っているもの |
|---|---|---|
| Domain | ToDo とタイトルのルール、リポジトリの契約 (ポート)、ユースケース | なし |
| Data | 契約を実装したリポジトリ、データソースとしての端末内データベースとサーバー API、マッパー | Domain |
| Presentation | 画面の状態: `TodoListViewModel` (MVVM)、`TodoListModel` (MV)、`TodoListState` と `TodoListIntent` (MVI) | Domain |
| App | コンポジションルート (`AppContainer`) とビュー | すべて |

サーバーも同じ考え方で分かれています。ToDo、タイトルのルール、ユースケース `AcceptChanges` と `GetChanges`、ストアの契約 `TodoStore` はドメインに、SQLite を使ったストアはデータレイヤーにあり、HTTP のルートはその外側にあります。

## サンプル一覧

| フォルダー | スタック | データベース |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | サーバー: Python, FastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | サーバー: TypeScript, Express | SQLite |
| [`server-java-spring`](../server-java-spring) | サーバー: Java, Spring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core (SQLite) |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite (生の SQL) |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core (SQLite) |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite (生の SQL) |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite (生の SQL) |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy (SQLite) |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite (生の SQL) |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy (SQLite) |

各フォルダーは単独でビルドでき、それぞれに README があります。README には、そのスタックでの役割、注目したい点、実行方法、テストについて書いています。1 つのフォルダーを読めば済むように、コードはあえてフォルダー間で重複させています。

## 試してみる

1. サーバーを起動します。Python のサーバーなら [mise](https://mise.jdx.dev/) で次のように起動します。

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   TypeScript と Java のサーバーも同じ手順で起動でき、同じ API で応答します。
2. アプリを実行します。手順は各フォルダーの README にあります。iOS と macOS は Xcode、Android は Android Studio か Gradle、Windows では .NET 10 SDK、Linux では mise を使います。
3. 同じサーバーに 2 つのアプリをつないで実行します。たとえば iOS シミュレーターと Android エミュレーターで動かし、一方での変更がもう一方に届くことを確かめます。

## 仕様とテスト

- [`spec/`](../spec) は、すべてのサンプルが従う仕様です。アプリ、ToDo とタイトルのルール、ユースケース、役割とその名前、レイヤー、同期のルール、API ([`openapi.yaml`](../spec/openapi.yaml))、シナリオ ([`scenarios.md`](../spec/scenarios.md)) を定めています。
- どのサーバーも、同じ HTTP テスト [`spec/api-tests`](../spec/api-tests) を自分自身に対して実行し、すべて通ります。
- どのアプリも、2 台の端末とインメモリのサーバーでアプリのシナリオ A1–A12 をテストし、さらにもう 1 つのテストで実際のサーバーにつなぎます。
- フォルダーごとに GitHub Actions のワークフローがあり、テスト、ビルド、実際のサーバーを相手にしたテストを実行します。

## バージョン

リリースには日付をもとに `YEAR.MONTH.N` 形式のタグを付けます。最初は `2026.12.0` です。同じ月の修正は次の N を使い (`2026.12.1`)、翌月以降の最初のリリースはまた 0 から始めます (`2027.01.0`)。各ブログ記事は執筆時のタグにリンクしているので、記事とコードはいつも一致します。各タグで何が変わったかは [CHANGELOG.md](../CHANGELOG.md) にまとめています。

## ライセンス

[MIT](../LICENSE)
