/** The domain: the to-do, its title rule, the store contract, and the use cases. Plain TypeScript only. */

export { InvalidTitle, TodoError } from "./errors.ts";
export type { TodoStore } from "./store.ts";
export { type Changes, MAX_TITLE_LENGTH, type Todo, type TodoChange, normalizeTitle } from "./todo.ts";
export { AcceptChanges, GetChanges } from "./use-cases.ts";
