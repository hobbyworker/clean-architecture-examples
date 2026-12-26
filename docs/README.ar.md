# أمثلة على Clean Architecture

<p><a href="../README.md">English</a> · <a href="README.ko.md">한국어</a> · <b>العربية</b> · <a href="README.de.md">Deutsch</a> · <a href="README.es.md">Español</a> · <a href="README.es-419.md">Español (Latinoamérica)</a> · <a href="README.fr.md">Français</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.it.md">Italiano</a> · <a href="README.ja.md">日本語</a> · <a href="README.pl.md">Polski</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pt-PT.md">Português (Portugal)</a> · <a href="README.ru.md">Русский</a> · <a href="README.th.md">ไทย</a> · <a href="README.vi.md">Tiếng Việt</a> · <a href="README.zh-Hans.md">简体中文</a> · <a href="README.zh-Hant.md">繁體中文</a></p>

تطبيق قائمة المهام نفسه مبنيٌّ وفق Clean Architecture على ثلاث وعشرين مجموعة تقنيات: ثلاثة خوادم، وعشرون تطبيقًا لأنظمة iOS وmacOS وAndroid وWindows وLinux. يحفظ كل تطبيق قائمته في قاعدة بيانات على الجهاز، ويعمل دون اتصال، ويتزامن مع أيٍّ من الخوادم، فتنتهي كل الأجهزة إلى القائمة نفسها. تختلف مجموعات التقنيات، أما السلوك والطبقات وأسماء الأجزاء فلا تختلف.

تتناول سلسلة من مقالات المدونة بـ 18 لغة هذه الأمثلة، مجموعةً تلو الأخرى. وتبدأ بثلاثة مقالات عن Clean Architecture نفسها: [ToDo: Clean Architecture (1) البنية والمصطلحات](https://hobbyworker.me/ar/posts/2026-12-07-todo-clean-architecture-1-structure-and-terms/). وتجد كل مقالات السلسلة في [تصنيف Clean Architecture](https://hobbyworker.me/ar/categories/clean-architecture/).

## ما تعرضه الأمثلة

- **قاعدة الاعتماديات (dependency rule) تفرضها عملية البناء.** يضع كل مثال طبقات Domain وData وPresentation في وحدات أو مشاريع منفصلة، أو يتحقق منها بأداة في حالة الخوادم وتطبيقات Linux. والشيفرة التي تخالف القاعدة يفشل بناؤها.
- **طبقة بيانات تعطي الأولوية للعمل دون اتصال (offline-first).** لا تقرأ الشاشة إلا من قاعدة البيانات على الجهاز. يُحفظ التغيير فيها ويُعلَّم بأنه معلّق، وتُرسل المزامنة التغييرات المعلّقة إلى الخادم وتجلب ما غيّرته الأجهزة الأخرى. ويفوز آخر تغيير يتلقاه الخادم.
- **الأدوار نفسها في كل مكان.** تحمل `TodoRepository` و`OfflineFirstTodoRepository` و`TodoMapper` و`AppContainer` وغيرها الأسماء نفسها والمسؤوليات نفسها في Swift وKotlin وC# وPython وTypeScript وJava.
- **خيار واحد في كل مرة.** كل مثالين يختلفان في خيار واحد فقط (MVVM أو MV، وCore Data أو SwiftData، وRoom أو SQLDelight، وWinUI 3 أو WPF، وGTK أو Qt) يُبيّنان ما يغيّره هذا الخيار وما يبقى على حاله.

## الطبقات

```text
App ---------> Presentation ---------> Domain
 |                                       ^
 +-------------> Data -------------------+

السهم يعني «يعرف»
```

| الطبقة | تحتوي | تعرف |
|---|---|---|
| Domain | المهمة وقاعدة عنوانها، وعقد المستودع (منفذ أو port)، وحالات الاستخدام | لا شيء |
| Data | المستودع الذي ينفّذ العقد، وقاعدة بيانات الجهاز وواجهة API الخاصة بالخادم بوصفهما مصدرَي بيانات، وأدوات التحويل (mappers) | Domain |
| Presentation | حالة الشاشة: `TodoListViewModel` (MVVM)، و`TodoListModel` (MV)، و`TodoListState` و`TodoListIntent` (MVI) | Domain |
| App | جذر التركيب (composition root)، أي `AppContainer`، وواجهات العرض | كل الطبقات |

تتبع الخوادم الفكرة نفسها: المهمة وقاعدة العنوان وحالتا الاستخدام `AcceptChanges` و`GetChanges` وعقد المخزن `TodoStore` في طبقة المجال (domain)، والمخزن المبني على SQLite في طبقة البيانات، ومسارات HTTP في الخارج.

## الأمثلة

| المجلد | مجموعة التقنيات | قاعدة البيانات |
|---|---|---|
| [`server-python-fastapi`](../server-python-fastapi) | خادم: Python وFastAPI | SQLite |
| [`server-ts-express`](../server-ts-express) | خادم: TypeScript وExpress | SQLite |
| [`server-java-spring`](../server-java-spring) | خادم: Java وSpring Boot | SQLite |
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
| [`windows-winui-mvvm-efcore`](../windows-winui-mvvm-efcore) | Windows: WinUI 3 (MVVM) | EF Core مع SQLite |
| [`windows-winui-mvvm-sqlite`](../windows-winui-mvvm-sqlite) | Windows: WinUI 3 (MVVM) | SQLite مع SQL مكتوب يدويًا |
| [`windows-wpf-mvvm-efcore`](../windows-wpf-mvvm-efcore) | Windows: WPF (MVVM) | EF Core مع SQLite |
| [`windows-wpf-mvvm-sqlite`](../windows-wpf-mvvm-sqlite) | Windows: WPF (MVVM) | SQLite مع SQL مكتوب يدويًا |
| [`linux-gtk-mvvm-sqlite`](../linux-gtk-mvvm-sqlite) | Linux: Python, GTK 4 (MVVM) | SQLite مع SQL مكتوب يدويًا |
| [`linux-gtk-mvvm-sqlalchemy`](../linux-gtk-mvvm-sqlalchemy) | Linux: Python, GTK 4 (MVVM) | SQLAlchemy مع SQLite |
| [`linux-qt-mvvm-sqlite`](../linux-qt-mvvm-sqlite) | Linux: Python, Qt 6 (MVVM) | SQLite مع SQL مكتوب يدويًا |
| [`linux-qt-mvvm-sqlalchemy`](../linux-qt-mvvm-sqlalchemy) | Linux: Python, Qt 6 (MVVM) | SQLAlchemy مع SQLite |

يُبنى كل مجلد بمفرده، وله ملف README خاص به: الأدوار في مجموعة التقنيات تلك، وما يستحق الانتباه فيها، وطريقة تشغيل المثال، واختباراته. والشيفرة مكررة بين المجلدات عن قصد، حتى يكفي أن تقرأ مجلدًا واحدًا.

## جرّبه

1. شغّل خادمًا، وليكن خادم Python، باستخدام [mise](https://mise.jdx.dev/):

   ```sh
   cd server-python-fastapi
   mise trust
   mise run serve        # http://127.0.0.1:8000
   ```

   ويُشغَّل خادما TypeScript وJava بالطريقة نفسها، ويقدّمان واجهة API نفسها.
2. شغّل تطبيقًا. يشرح ملف README في مجلده الطريقة: Xcode لـ iOS وmacOS، وAndroid Studio أو Gradle لـ Android، و.NET 10 SDK على Windows، وmise على Linux.
3. شغّل تطبيقين متصلين بالخادم نفسه، مثل محاكي iOS ومحاكي Android، وراقب التغيير الذي تجريه في أحدهما وهو يصل إلى الآخر.

## المواصفات والاختبارات

- مجلد [`spec/`](../spec) هو المرجع الذي يتبعه كل مثال: التطبيق، والمهمة وقاعدة عنوانها، وحالات الاستخدام، والأدوار وأسماؤها، والطبقات، وقواعد المزامنة، وواجهة API ([`openapi.yaml`](../spec/openapi.yaml))، والسيناريوهات ([`scenarios.md`](../spec/scenarios.md)).
- يجتاز كل خادم اختبارات HTTP نفسها، [`spec/api-tests`](../spec/api-tests)، وهي تُشغَّل عليه هو نفسه.
- يختبر كل تطبيق سيناريوهات التطبيقات A1–A12 بجهازين وخادم في الذاكرة، ويتعامل مع خادم حقيقي في اختبار إضافي.
- لكل مجلد سير عمل خاص به في GitHub Actions: الاختبارات، والبناء، والاختبار مع خادم حقيقي.

## الإصدارات

تُوسَم الإصدارات بحسب التاريخ بالصيغة `YEAR.MONTH.N`، بدءًا من `2026.12.0`. ويأخذ الإصلاح في الشهر نفسه قيمة N التالية (`2026.12.1`)، أما أول إصدار في شهر لاحق فيبدأ من 0 مجددًا (`2027.01.0`). ويشير كل مقال في المدونة إلى الوسم الذي كُتب بناءً عليه، فيتطابق المقال والشيفرة دائمًا. ويسرد ملف [CHANGELOG.md](../CHANGELOG.md) ما غيّره كل وسم.

## الترخيص

[MIT](../LICENSE)
