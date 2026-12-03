# server-ts-express

The to-do sync server of this repository on TypeScript, Express, and SQLite. It implements [`spec/openapi.yaml`](../spec/openapi.yaml) by the rules in [`spec/README.md`](../spec/README.md).

## Roles

| Role | Layer | Here |
|---|---|---|
| To-do and the title rule | Domain | `Todo`, `TodoChange`, `normalizeTitle` in [`domain/todo.ts`](src/domain/todo.ts) |
| Errors | Domain | `InvalidTitle` in [`domain/errors.ts`](src/domain/errors.ts) |
| Store contract | Domain | `TodoStore` in [`domain/store.ts`](src/domain/store.ts) |
| Use cases | Domain | `AcceptChanges`, `GetChanges` in [`domain/use-cases.ts`](src/domain/use-cases.ts) |
| Store on SQLite | Data | `SqliteTodoStore` in [`data/sqlite-store.ts`](src/data/sqlite-store.ts) |
| HTTP routes, API models, mapper | Web | `buildApp` in [`web/api.ts`](src/web/api.ts) |
| Composition root | App | `AppContainer` in [`container.ts`](src/container.ts) |

The domain imports no package; the web and data layers import the domain but not each other; only `container.ts` knows the concrete classes. [dependency-cruiser](https://github.com/sverweij/dependency-cruiser) checks this, `import type` included (`mise run layers`, rules in `.dependency-cruiser.cjs`), so code that breaks the rule fails CI. TypeScript stays on 6.0 because dependency-cruiser, which reads the code through the TypeScript compiler, supports TypeScript up to 6.x and from 7.1, but not 7.0.

The database is Node's built-in `node:sqlite`. [zod](https://zod.dev/) checks each push against the forms that [`spec/README.md`](../spec/README.md#server) gives, as strictly as the other servers do: no extra fields, no `"true"` or `1` for `true`, and ids and times in one form only.

## Run

Needs [mise](https://mise.jdx.dev/). The first time, run `mise trust` in this folder.

```sh
mise run serve
```

The server listens on http://127.0.0.1:8000 and keeps the list in `todo.db` in this folder. `TODO_DB` and `PORT` change them.

There is no build step: Node runs the `.ts` files as they are, removing the types, and `tsc` only checks them. mise installs the npm packages the first time a task needs them.

## Tests

| Task | What it runs |
|---|---|
| `mise run test` | Checks the types, then runs the title rule and the server scenarios S1–S11 through the routes on a fresh database |
| `mise run layers` | The dependency rule between the layers |
| `mise run api-test` | Starts the server on an empty database and runs [`spec/api-tests`](../spec/api-tests), the same HTTP tests every server in this repository runs |
| `mise run ci` | All three, as CI does |
