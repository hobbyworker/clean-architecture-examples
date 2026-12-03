import type { TodoStore } from "./store.ts";
import { type Changes, type TodoChange, normalizeTitle } from "./todo.ts";

/** Store the to-dos an app sends. The change the server receives last wins, so there is no merging here. */
export class AcceptChanges {
  readonly #store: TodoStore;

  constructor(store: TodoStore) {
    this.#store = store;
  }

  execute(changes: readonly TodoChange[]): Changes {
    // Check every title before storing anything: one invalid to-do rejects the whole request.
    const normalized = changes.map((change) => ({ ...change, title: normalizeTitle(change.title) }));
    return this.#store.apply(normalized);
  }
}

/** The to-dos changed after the revision an app already has. */
export class GetChanges {
  readonly #store: TodoStore;

  constructor(store: TodoStore) {
    this.#store = store;
  }

  execute(since: number): Changes {
    return this.#store.changesSince(since);
  }
}
