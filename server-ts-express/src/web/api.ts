/**
 * The routes of spec/openapi.yaml. API models live here, and the mapper turns them into domain objects and back,
 * so the domain never sees a request body and the API never sees a domain type.
 */

import express, { type Express, type NextFunction, type Request, type Response } from "express";
import * as z from "zod";

import { type AcceptChanges, type Changes, type GetChanges, InvalidTitle, type TodoChange } from "../domain/index.ts";

/** A request that breaks openapi.yaml: 400 `invalid_request`. The message starts with where, as "body.changes.0.id". */
class InvalidRequest extends Error {
  override name = "InvalidRequest";
}

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

// An RFC 3339 date-time with a time zone, such as 2026-12-03T10:15:30.123Z or 2026-12-03T19:15:30.123+09:00.
const DATE_TIME =
  /^([0-9]{4})-([0-9]{2})-([0-9]{2})[Tt]([0-9]{2}):([0-9]{2}):([0-9]{2})(?:\.([0-9]+))?(?:Z|([+-])([0-9]{2}):([0-9]{2}))$/;

/**
 * `updatedAt` as a Date, or undefined when it is not an RFC 3339 date-time with a time zone in the years 1–9999.
 * Digits after the milliseconds are dropped, as the API keeps milliseconds. A leap second (:60) is refused.
 */
function parseTime(text: string): Date | undefined {
  const match = DATE_TIME.exec(text);
  if (match === null) return undefined;
  const [year = 0, month = 0, day = 0, hour = 0, minute = 0, second = 0] = match.slice(1, 7).map(Number);
  const millis = Number((match[7] ?? "").padEnd(3, "0").slice(0, 3));
  const offsetHours = Number(match[9] ?? 0);
  const offsetMinutes = Number(match[10] ?? 0);
  if (year < 1 || offsetHours > 23 || offsetMinutes > 59) return undefined;

  // Read the fields as if they were UTC. A date or time that does not exist (February 30, 24:00) comes back changed.
  const local = new Date(0);
  local.setUTCFullYear(year, month - 1, day);
  local.setUTCHours(hour, minute, second, millis);
  const exists = local.getUTCFullYear() === year && local.getUTCMonth() === month - 1 && local.getUTCDate() === day &&
    local.getUTCHours() === hour && local.getUTCMinutes() === minute && local.getUTCSeconds() === second;
  if (!exists) return undefined;

  const offset = (match[8] === "-" ? -1 : 1) * (offsetHours * 60 + offsetMinutes);
  const time = new Date(local.getTime() - offset * 60_000);
  const utcYear = time.getUTCFullYear();
  return utcYear >= 1 && utcYear <= 9999 ? time : undefined;
}

const INT64_MAX = 2n ** 63n - 1n;

/** `since`: absent means 0; otherwise decimal digits, at most the largest revision SQLite can hold. */
function parseSince(value: unknown): number {
  if (value === undefined) return 0;
  if (typeof value !== "string" || !/^[0-9]+$/.test(value) || BigInt(value) > INT64_MAX) {
    throw new InvalidRequest("query.since: Input should be an integer, 0 or greater");
  }
  return Number(value);
}

/** A to-do as an app sends it (TodoChange in openapi.yaml). Strict: no extra fields, no "true" for true. */
const TodoChangeBody = z.strictObject({
  // Any case is accepted, as RFC 9562 allows; the server keeps the lowercase form.
  id: z.string().regex(UUID, "Input should be a valid UUID").transform((id) => id.toLowerCase()),
  // An unpaired UTF-16 surrogate, which JSON can carry as an escape, is no character at all, and SQLite would store
  // it as U+FFFD.
  title: z.string().refine((title) => title.isWellFormed(), "Input should be valid Unicode text"),
  isDone: z.boolean(),
  updatedAt: z.string().transform((text, context) => {
    const time = parseTime(text);
    if (time === undefined) {
      context.addIssue({ code: "custom", message: "Input should be a date-time with a time zone, such as Z" });
      return z.NEVER;
    }
    return time;
  }),
  deleted: z.boolean(),
});

const PushBody = z.strictObject({ changes: z.array(TodoChangeBody).min(1).max(500) });

interface TodoBody {
  id: string;
  title: string;
  isDone: boolean;
  updatedAt: string;
  deleted: boolean;
  revision: number;
}

interface ChangesBody {
  changes: TodoBody[];
  latestRevision: number;
}

function toDomain(body: z.infer<typeof TodoChangeBody>): TodoChange {
  return { id: body.id, title: body.title, isDone: body.isDone, updatedAt: body.updatedAt, deleted: body.deleted };
}

function toApi(changes: Changes): ChangesBody {
  return {
    changes: changes.todos.map((todo) => ({
      id: todo.id,
      title: todo.title,
      isDone: todo.isDone,
      updatedAt: todo.updatedAt.toISOString(), // UTC with milliseconds and a Z: 2026-12-03T10:15:30.123Z
      deleted: todo.deleted,
      revision: todo.revision,
    })),
    latestRevision: changes.latestRevision,
  };
}

/**
 * The body of a push as JSON. It is read as UTF-8 whatever charset the request names, as RFC 8259 says for
 * application/json, and bytes that are not UTF-8 are refused instead of turning into U+FFFD.
 */
function readJson(body: unknown): unknown {
  if (!Buffer.isBuffer(body)) {
    throw new InvalidRequest("body: Input should be a JSON object, sent as application/json");
  }
  try {
    return JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(body));
  } catch (error) {
    throw new InvalidRequest(`body: ${error instanceof Error ? error.message : "Invalid JSON"}`);
  }
}

function sendError(res: Response, code: "invalid_request" | "invalid_title", message: string): void {
  res.status(400).json({ error: { code, message } });
}

/** An error express.raw() raises for a body it will not read: too large, or compressed. */
function isUnreadableBody(error: unknown): error is Error {
  return error instanceof Error && "status" in error && typeof error.status === "number" && error.status < 500;
}

// Where the routes are, for the answer to a method they do not take.
const ALLOWED_METHODS = new Map([["/health", "GET"], ["/todos/changes", "GET, POST"]]);

/** The HTTP routes, given the use cases they call. The composition root decides which store is behind them. */
export function buildApp(acceptChanges: AcceptChanges, getChanges: GetChanges): Express {
  const app = express();
  app.disable("x-powered-by");
  app.set("etag", false); // the changes are never answered with 304

  app.get("/health", (_req, res) => {
    res.json({ status: "ok" });
  });

  app.get("/todos/changes", (req, res) => {
    res.json(toApi(getChanges.execute(parseSince(req.query.since))));
  });

  // A full push (500 to-dos of 200 characters) is about 1 MB of JSON; Express would stop at 100 KB. A compressed
  // body is refused, as the other servers refuse it.
  const bytes = express.raw({ type: ["application/json", "application/*+json"], limit: "10mb", inflate: false });

  app.post("/todos/changes", bytes, (req, res) => {
    // Check the whole request before the use case runs: a bad field anywhere is invalid_request, never a half push.
    const body = PushBody.safeParse(readJson(req.body));
    if (!body.success) {
      const issue = body.error.issues[0];
      const where = ["body", ...(issue?.path ?? [])].map(String).join(".");
      throw new InvalidRequest(`${where}: ${issue?.message ?? "Invalid request"}`);
    }
    res.json(toApi(acceptChanges.execute(body.data.changes.map(toDomain))));
  });

  // Any other path or method gets the same answer as from the other servers in this repository.
  app.use((req, res) => {
    const allowed = ALLOWED_METHODS.get(req.path);
    if (allowed === undefined) {
      res.status(404).json({ detail: "Not Found" });
    } else {
      res.status(405).set("Allow", allowed).json({ detail: "Method Not Allowed" });
    }
  });

  app.use((error: unknown, _req: Request, res: Response, _next: NextFunction) => {
    if (error instanceof InvalidRequest) {
      sendError(res, "invalid_request", error.message);
    } else if (error instanceof InvalidTitle) {
      sendError(res, "invalid_title", error.message);
    } else if (isUnreadableBody(error)) {
      sendError(res, "invalid_request", `body: ${error.message}`);
    } else {
      console.error(error);
      res.status(500).type("text/plain").send("Internal Server Error");
    }
  });

  return app;
}
