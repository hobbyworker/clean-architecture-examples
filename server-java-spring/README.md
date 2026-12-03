# server-java-spring

The to-do sync server of this repository on Java, Spring Boot, and SQLite. It implements [`spec/openapi.yaml`](../spec/openapi.yaml) by the rules in [`spec/README.md`](../spec/README.md).

## Roles

| Role | Layer | Here |
|---|---|---|
| To-do and the title rule | Domain | `Todo`, `TodoChange`, `TodoTitle` in [`domain/`](src/main/java/com/example/todo/domain) |
| Errors | Domain | `TodoError`, `InvalidTitle` in [`domain/`](src/main/java/com/example/todo/domain) |
| Store contract | Domain | `TodoStore` in [`domain/TodoStore.java`](src/main/java/com/example/todo/domain/TodoStore.java) |
| Use cases | Domain | `AcceptChanges`, `GetChanges` in [`domain/`](src/main/java/com/example/todo/domain) |
| Store on SQLite | Data | `SqliteTodoStore` in [`data/SqliteTodoStore.java`](src/main/java/com/example/todo/data/SqliteTodoStore.java) |
| HTTP routes, API models, mapper | Web | `TodoController`, `ApiModels`, `ApiMapper`, `ApiErrors` in [`web/`](src/main/java/com/example/todo/web) |
| Composition root | App | `AppContainer` in [`AppContainer.java`](src/main/java/com/example/todo/AppContainer.java) |

The domain uses no framework, not even a Spring annotation; the web and data layers use the domain but not each other; only `AppContainer` knows the concrete classes. Spring creates the objects only from the `@Bean` methods of `AppContainer`, with no component scan. [ArchUnit](https://www.archunit.org/) checks the rule on the compiled classes (`mise run layers`, rules in [`LayerRulesTest.java`](src/test/java/com/example/todo/LayerRulesTest.java)), so code that breaks it fails CI.

The store opens SQLite itself through sqlite-jdbc and Spring's `JdbcClient`, without Spring Boot's `DataSource` setup. A push body is read from the JSON tree by hand (`ApiMapper`), in the forms that [`spec/README.md`](../spec/README.md#server) gives and as strictly as the other servers read it: Jackson's data binding would take `"true"` and `1` as `true` and `5` as `"5"`, and skip extra fields.

## Run

Needs [mise](https://mise.jdx.dev/). The first time, run `mise trust` in this folder.

```sh
mise run serve
```

The server listens on http://127.0.0.1:8000 and keeps the list in `todo.db` in this folder. `TODO_DB` and `PORT` change them. The first run downloads Gradle (through the wrapper, `./gradlew`) and the libraries.

## Tests

| Task | What it runs |
|---|---|
| `mise run test` | The title rule, and the server scenarios S1–S11 through the routes on a fresh database |
| `mise run layers` | The dependency rule between the layers |
| `mise run api-test` | Builds the jar, starts the server on an empty database and runs [`spec/api-tests`](../spec/api-tests), the same HTTP tests every server in this repository runs |
| `mise run ci` | All three, as CI does |
