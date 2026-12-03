// The server scenarios of spec/scenarios.md (S1–S11), through the HTTP routes, on a fresh database each time.

import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { once } from "node:events";
import { mkdtempSync, rmSync } from "node:fs";
import type { AddressInfo } from "node:net";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";

import { AppContainer } from "../src/container.ts";

type Json = Record<string, unknown>;

interface Api {
  get(path: string): Promise<Response>;
  post(path: string, body: unknown): Promise<Response>;
  close(): Promise<void>;
}

/** The app of a new container on `database`, listening on a free port. */
async function serve(database: string): Promise<Api> {
  const server = new AppContainer(database).app.listen(0, "127.0.0.1");
  await once(server, "listening");
  const url = `http://127.0.0.1:${(server.address() as AddressInfo).port}`;
  return {
    get: (path) => fetch(url + path),
    post: (path, body) =>
      fetch(url + path, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) }),
    close: () => new Promise((resolve) => server.close(() => resolve())),
  };
}

let folder: string;
let api: Api;

beforeEach(async () => {
  folder = mkdtempSync(join(tmpdir(), "todo-server-"));
  api = await serve(join(folder, "todo.db"));
});

afterEach(async () => {
  await api.close();
  rmSync(folder, { recursive: true, force: true });
});

function change(title = "Buy milk", { id = randomUUID() as string, deleted = false } = {}): Json {
  return { id, title, isDone: false, updatedAt: "2026-12-03T10:15:30.123Z", deleted };
}

function push(...changes: Json[]): Promise<Response> {
  return api.post("/todos/changes", { changes });
}

async function stored(since = 0, from: Api = api): Promise<{ changes: Json[]; latestRevision: number }> {
  const response = await from.get(`/todos/changes?since=${since}`);
  assert.equal(response.status, 200);
  return (await response.json()) as { changes: Json[]; latestRevision: number };
}

async function errorCode(response: Response): Promise<unknown> {
  return ((await response.json()) as { error: { code: string } }).error.code;
}

test("S1 an empty server", async () => {
  assert.deepEqual(await stored(), { changes: [], latestRevision: 0 });
});

test("S2 push one", async () => {
  const sent = change();
  const response = await push(sent);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { changes: [{ ...sent, revision: 1 }], latestRevision: 1 });
  assert.deepEqual(await stored(), { changes: [{ ...sent, revision: 1 }], latestRevision: 1 });
});

test("S3 the title is trimmed", async () => {
  const response = await push(change("  Buy milk  "));
  assert.equal(((await response.json()) as { changes: Json[] }).changes[0]?.title, "Buy milk");
  assert.equal((await stored()).changes[0]?.title, "Buy milk");
});

test("S4 one blank title rejects the request", async () => {
  const response = await push(change("Buy milk"), change("   "));
  assert.equal(response.status, 400);
  assert.equal(await errorCode(response), "invalid_title");
  assert.deepEqual(await stored(), { changes: [], latestRevision: 0 });
});

for (const letter of ["가", "😀"]) {
  test(`S5 the title length counts code points (${letter})`, async () => {
    assert.equal((await push(change(letter.repeat(200)))).status, 200);
    const response = await push(change(letter.repeat(201)));
    assert.equal(response.status, 400);
    assert.equal(await errorCode(response), "invalid_title");
  });
}

test("S6 the change received last wins", async () => {
  const id = randomUUID();
  await push(change("First", { id }));
  await push(change("Second", { id }));
  const { changes } = await stored();
  assert.deepEqual(changes.map((todo) => [todo.title, todo.revision]), [["Second", 2]]);
});

test("S7 since returns only later changes", async () => {
  for (const title of ["One", "Two", "Three"]) {
    await push(change(title));
  }
  const body = await stored(2);
  assert.deepEqual(body.changes.map((todo) => [todo.title, todo.revision]), [["Three", 3]]);
  assert.equal(body.latestRevision, 3);
});

test("S8 a deletion is kept", async () => {
  await push(change("Buy milk", { deleted: true }));
  assert.equal((await stored()).changes[0]?.deleted, true);
});

const { title: _, ...withoutTitle } = change();

const invalidBodies: [string, unknown][] = [
  ["missing field", { changes: [withoutTitle] }],
  ["extra field", { changes: [{ ...change(), color: "red" }] }],
  ["bad id", { changes: [change("Buy milk", { id: "not-a-uuid" })] }],
  ["isDone not boolean", { changes: [{ ...change(), isDone: "yes" }] }],
  ["time without zone", { changes: [{ ...change(), updatedAt: "2026-12-03T10:15:30" }] }],
  ["empty", { changes: [] }],
  ["extra key", { changes: [change()], extra: true }],
  ["id in braces", { changes: [change("Buy milk", { id: "{0b7e3c1e-5d4a-4f6b-9a1c-2e3f4a5b6c7d}" })] }],
  ["space for T", { changes: [{ ...change(), updatedAt: "2026-12-03 10:15:30.123Z" }] }],
  ["before year 1 in UTC", { changes: [{ ...change(), updatedAt: "0001-01-01T00:00:00+01:00" }] }],
];

for (const [name, body] of invalidBodies) {
  test(`S9 an invalid request (${name})`, async () => {
    const response = await api.post("/todos/changes", body);
    assert.equal(response.status, 400);
    assert.equal(await errorCode(response), "invalid_request");
    assert.deepEqual(await stored(), { changes: [], latestRevision: 0 });
  });
}

test("S9 an unpaired surrogate in a title", async () => {
  // JSON.stringify writes the lone surrogate as the escape \ud800, which is how an app could send it.
  const response = await api.post("/todos/changes", { changes: [change("Tea\uD800")] });
  assert.equal(response.status, 400);
  assert.equal(await errorCode(response), "invalid_request");
  assert.deepEqual(await stored(), { changes: [], latestRevision: 0 });
});

for (const query of ["since=-1", "since=abc", "since=9223372036854775808", "since=1&since=2"]) {
  test(`S10 a bad since (${query})`, async () => {
    const response = await api.get(`/todos/changes?${query}`);
    assert.equal(response.status, 400);
    assert.equal(await errorCode(response), "invalid_request");
  });
}

test("S11 health", async () => {
  const response = await api.get("/health");
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { status: "ok" });
});

test("updatedAt comes back in UTC", async () => {
  const response = await push({ ...change(), updatedAt: "2026-12-03T19:15:30.123+09:00" });
  assert.equal(((await response.json()) as { changes: Json[] }).changes[0]?.updatedAt, "2026-12-03T10:15:30.123Z");
});

test("the list survives a restart", async () => {
  await push(change("Kept"));
  const restarted = await serve(join(folder, "todo.db"));
  try {
    assert.deepEqual((await stored(0, restarted)).changes.map((todo) => todo.title), ["Kept"]);
  } finally {
    await restarted.close();
  }
});
