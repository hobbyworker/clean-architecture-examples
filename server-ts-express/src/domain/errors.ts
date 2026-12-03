/** Every error the domain throws. */
export class TodoError extends Error {
  override name = "TodoError";
}

/** A title that is empty after trimming, or longer than 200 code points. */
export class InvalidTitle extends TodoError {
  override name = "InvalidTitle";
}
