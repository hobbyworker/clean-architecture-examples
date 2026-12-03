// The title rule in the domain, with no web or database around it.

import assert from "node:assert/strict";
import { test } from "node:test";

import { InvalidTitle, normalizeTitle } from "../src/domain/index.ts";

test("trims spaces and newlines", () => {
  assert.equal(normalizeTitle("  Buy milk\n"), "Buy milk");
});

for (const title of ["", "   ", "\n\t "]) {
  test(`rejects a blank title ${JSON.stringify(title)}`, () => {
    assert.throws(() => normalizeTitle(title), InvalidTitle);
  });
}

for (const letter of ["가", "😀"]) {
  test(`counts code points (${letter})`, () => {
    assert.equal(normalizeTitle(letter.repeat(200)), letter.repeat(200));
    assert.throws(() => normalizeTitle(letter.repeat(201)), InvalidTitle);
  });
}

for (const [name, space] of [["U+0085", "\u0085"], ["U+00A0", "\u00A0"], ["U+3000", "\u3000"]]) {
  test(`trims Unicode whitespace (${name})`, () => {
    assert.equal(normalizeTitle(`${space}Tea${space}`), "Tea");
  });
}

for (const [name, other] of [["U+001F", "\u001F"], ["U+200B", "\u200B"]]) {
  test(`keeps characters that are not whitespace (${name})`, () => {
    assert.equal(normalizeTitle(`${other}Tea${other}`), `${other}Tea${other}`);
  });
}
