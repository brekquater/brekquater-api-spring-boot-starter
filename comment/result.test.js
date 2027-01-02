// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const test = require("node:test");
const { read, render, write } = require("./result.js");

const SOURCE = {
  commit: "1f0e8cf00000000000000000000000000000beef",
  commitUrl: "https://github.test/acme/shop/commit/1f0e8cf",
  logUrl: "https://github.test/acme/shop/actions/runs/7",
};
const FAILED = {
  document: "target/openapi.json",
  failOn: "major",
  status: 1,
  output: "API assessment: score 64 of 100, grade F.\nBLOCKER BQ-SEC-001: Operation declares no security.\n",
};

test("a failed check shows its score, its severity and where it ran", () => {
  const markdown = render(FAILED, SOURCE);
  assert.match(markdown, /^### .*\[Brekquater API check\]\(.*\): 64 of 100, grade F ⚠️$/m);
  assert.match(markdown, /Failed at `MAJOR`/);
  assert.match(markdown, /\[`1f0e8cf`\]\(https:\/\/github\.test\/acme\/shop\/commit\/1f0e8cf\)/);
  assert.match(markdown, /actions\/runs\/7/);
  assert.match(markdown, /BLOCKER BQ-SEC-001/);
});

test("a passed check says at which severity", () => {
  assert.match(render({ ...FAILED, status: 0 }, SOURCE), /✅[^]*Passed at `MAJOR`/);
});

test("the title shows a logo that the website has, for light and for dark pages", () => {
  const images = [...render(FAILED, SOURCE).matchAll(/"https:\/\/starter\.brekquater\.com\/api\/(img\/[^"]+)"/g)];
  assert.equal(images.length, 2);
  for (const [, image] of images) {
    assert.ok(fs.existsSync(path.join(__dirname, "../website/static", image)), image);
  }
});

test("a check that cannot fail is not shown as passed", () => {
  const markdown = render({ ...FAILED, status: 0, failOn: "NONE" }, SOURCE);
  assert.match(markdown, /Findings are reported only/);
  assert.doesNotMatch(markdown, /✅/);
});

test("a document that could not be read is not shown as failed", () => {
  const markdown = render({ ...FAILED, status: 2, output: "There is no OpenAPI document at x.json." }, SOURCE);
  assert.match(markdown, /^### .*\[Brekquater API check\]\([^)]*\) ⚠️$/m);
  assert.match(markdown, /Not checked/);
});

test("nothing in the result can leave its code block or table cell", () => {
  const markdown = render(
    { ...FAILED, document: "a`|\n# @someone", failOn: "`@someone`", output: "x\n```\n# @someone\n`````\n" },
    SOURCE,
  );
  assert.equal(markdown.match(/`{3,}/g).length, 2);
  assert.match(markdown, /\| 📄 Document \| `a {3}# @someone` \|/);
  assert.doesNotMatch(markdown.split("```text")[0].replace(/`[^`]*`/g, ""), /@someone/);
});

test("long output is cut to what a comment can hold", () => {
  const markdown = render({ ...FAILED, output: "x".repeat(200_000) }, SOURCE);
  assert.ok(markdown.length < 65_536);
  assert.match(markdown, /cut here; the full log has the rest/);
});

test("a result file reads back as it was written, and a missing one as nothing", (context) => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), "brekquater-"));
  context.after(() => fs.rmSync(directory, { recursive: true }));
  const file = path.join(directory, "result.json");
  assert.equal(read(file), undefined);
  write(file, FAILED);
  assert.deepEqual(read(file), FAILED);
});
