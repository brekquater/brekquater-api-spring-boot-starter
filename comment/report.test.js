// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const test = require("node:test");
const { report } = require("./report.js");
const { read } = require("./result.js");

test("the result goes to a file and to the run's page, at the commit that was pushed", async (context) => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), "brekquater-"));
  context.after(() => fs.rmSync(directory, { recursive: true }));
  fs.writeFileSync(path.join(directory, "output.txt"), "API assessment: score 82 of 100, grade B.\n");
  const outputs = {};
  const pages = [];
  const summary = { addRaw: (text) => ({ write: async () => pages.push(text) }) };

  await report({
    context: {
      payload: { pull_request: { head: { sha: "1f0e8cfbeef" } } },
      sha: "a-merge-commit",
      serverUrl: "https://github.test",
      repo: { owner: "acme", repo: "shop" },
      runId: 9,
    },
    core: { setOutput: (name, value) => (outputs[name] = value), summary },
    environment: { DIRECTORY: directory, DOCUMENT: "openapi.json", FAIL_ON: "MAJOR", STATUS: "0" },
  });

  const result = read(outputs["result-file"]);
  assert.equal(result.status, 0);
  assert.equal(result.document, "openapi.json");
  assert.match(pages[0], /82 of 100, grade B[^]*commit\/1f0e8cfbeef[^]*runs\/9/);
});
