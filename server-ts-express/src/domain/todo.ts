import { InvalidTitle } from "./errors.ts";

export const MAX_TITLE_LENGTH = 200;

// The whitespace of the title rule: the 25 characters with the Unicode White_Space property.
// String.prototype.trim() would also remove U+FEFF, and keep U+0085.
const SPACE = /^\p{White_Space}$/u;

/**
 * The title rule: leading and trailing whitespace (newlines too) removed, then 1–200 Unicode code points.
 *
 * `title.length` counts UTF-16 units, so one emoji would count as two; iterating a string goes by code points.
 */
export function normalizeTitle(title: string): string {
  let start = 0;
  let end = title.length;
  while (start < end && SPACE.test(title.charAt(start))) start += 1;
  while (end > start && SPACE.test(title.charAt(end - 1))) end -= 1;
  const trimmed = title.slice(start, end);

  if (trimmed === "") {
    throw new InvalidTitle("The title is empty.");
  }
  let length = 0;
  for (const _ of trimmed) {
    length += 1;
    if (length > MAX_TITLE_LENGTH) {
      throw new InvalidTitle(`The title is longer than ${MAX_TITLE_LENGTH} characters.`);
    }
  }
  return trimmed;
}

/** A to-do as an app sends it. */
export interface TodoChange {
  readonly id: string;
  readonly title: string;
  readonly isDone: boolean;
  readonly updatedAt: Date;
  readonly deleted: boolean;
}

/** A to-do as the server keeps it: the change plus the revision the server gave it (higher = received later). */
export interface Todo extends TodoChange {
  readonly revision: number;
}

/** To-dos and the latest revision on the server, read together so an app never skips a change. */
export interface Changes {
  readonly todos: readonly Todo[];
  readonly latestRevision: number;
}
