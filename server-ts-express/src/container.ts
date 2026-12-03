/** The composition root (`AppContainer`): the only module that knows the concrete classes and wires them. */

import type { Express } from "express";

import { SqliteTodoStore } from "./data/index.ts";
import { AcceptChanges, GetChanges } from "./domain/index.ts";
import { buildApp } from "./web/index.ts";

export class AppContainer {
  readonly acceptChanges: AcceptChanges;
  readonly getChanges: GetChanges;
  readonly app: Express;

  constructor(database: string) {
    const store = new SqliteTodoStore(database);
    this.acceptChanges = new AcceptChanges(store);
    this.getChanges = new GetChanges(store);
    this.app = buildApp(this.acceptChanges, this.getChanges);
  }
}

/** `node src/container.ts`: serve on 127.0.0.1, port PORT (default 8000), database TODO_DB (default todo.db here). */
export function main(): void {
  const port = Number(process.env.PORT ?? "8000");
  const { app } = new AppContainer(process.env.TODO_DB ?? "todo.db");
  app.listen(port, "127.0.0.1", (error) => {
    if (error) throw error;
    console.log(`Listening on http://127.0.0.1:${port}`);
  });
}

if (import.meta.main) {
  main();
}
