import { DatabaseSync, type StatementSync } from "node:sqlite";

import type { Changes, Todo, TodoChange, TodoStore } from "../domain/index.ts";

const SCHEMA = `
CREATE TABLE IF NOT EXISTS todos (
    id         TEXT PRIMARY KEY,
    title      TEXT    NOT NULL,
    is_done    INTEGER NOT NULL,
    updated_at TEXT    NOT NULL,
    deleted    INTEGER NOT NULL,
    revision   INTEGER NOT NULL UNIQUE
)`;

interface TodoRow {
  id: string;
  title: string;
  is_done: number;
  updated_at: string;
  deleted: number;
  revision: number;
}

function rowToTodo(row: TodoRow): Todo {
  return {
    id: row.id,
    title: row.title,
    isDone: row.is_done !== 0,
    updatedAt: new Date(row.updated_at),
    deleted: row.deleted !== 0,
    revision: row.revision,
  };
}

/**
 * `TodoStore` on one SQLite file, through Node's built-in `node:sqlite`.
 *
 * The calls are synchronous, so this process runs one at a time. A write still takes SQLite's write lock before it
 * reads the latest revision (BEGIN IMMEDIATE), so no other connection to the file can give out the same revision.
 * A read runs in one transaction, so the to-dos and the latest revision match.
 */
export class SqliteTodoStore implements TodoStore {
  readonly #db: DatabaseSync;
  readonly #upsert: StatementSync;
  readonly #since: StatementSync;
  readonly #latest: StatementSync;

  constructor(path: string) {
    this.#db = new DatabaseSync(path, { timeout: 10_000 });
    this.#db.exec(SCHEMA);
    this.#upsert = this.#db.prepare(`
      INSERT INTO todos (id, title, is_done, updated_at, deleted, revision)
      VALUES (?, ?, ?, ?, ?, ?)
      ON CONFLICT (id) DO UPDATE SET
          title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
          deleted = excluded.deleted, revision = excluded.revision`);
    this.#since = this.#db.prepare("SELECT * FROM todos WHERE revision > ? ORDER BY revision");
    this.#latest = this.#db.prepare("SELECT COALESCE(MAX(revision), 0) AS latest FROM todos");
  }

  apply(changes: readonly TodoChange[]): Changes {
    return this.#transaction("BEGIN IMMEDIATE", () => {
      let revision = this.#latestRevision();
      const stored: Todo[] = [];
      for (const change of changes) {
        revision += 1;
        const todo: Todo = { ...change, revision };
        // updatedAt is stored as the API writes it: UTC with milliseconds and a Z, 2026-12-03T10:15:30.123Z.
        this.#upsert.run(
          todo.id, todo.title, todo.isDone ? 1 : 0, todo.updatedAt.toISOString(), todo.deleted ? 1 : 0, todo.revision,
        );
        stored.push(todo);
      }
      return { todos: stored, latestRevision: revision };
    });
  }

  changesSince(revision: number): Changes {
    return this.#transaction("BEGIN", () => {
      const rows = this.#since.all(revision) as unknown as TodoRow[];
      return { todos: rows.map(rowToTodo), latestRevision: this.#latestRevision() };
    });
  }

  #latestRevision(): number {
    return (this.#latest.get() as { latest: number }).latest;
  }

  #transaction<T>(begin: string, work: () => T): T {
    this.#db.exec(begin);
    try {
      const result = work();
      this.#db.exec("COMMIT");
      return result;
    } catch (error) {
      this.#db.exec("ROLLBACK");
      throw error;
    }
  }
}
