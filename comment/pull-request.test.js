// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const test = require("node:test");
const { comment } = require("./pull-request.js");
const { write } = require("./result.js");

const MARKER = "<!-- brekquater-api-check -->";
const COMMIT = "1f0e8cf00000000000000000000000000000beef";
const AT_COMMIT = [{ number: 6, head: { sha: COMMIT } }];
const BASE = { serverUrl: "https://github.test", repo: { owner: "acme", repo: "shop" }, runId: 9 };
const AFTER_CI = {
  ...BASE,
  eventName: "workflow_run",
  payload: {
    workflow_run: {
      head_sha: COMMIT,
      head_branch: "orders",
      head_repository: { owner: { login: "contributor" } },
      html_url: "https://github.test/acme/shop/actions/runs/7",
    },
  },
};
const IN_CI = {
  ...BASE,
  eventName: "pull_request",
  payload: { pull_request: { number: 8, head: { sha: COMMIT } } },
};

function resultFile(context) {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), "brekquater-"));
  context.after(() => fs.rmSync(directory, { recursive: true }));
  const file = path.join(directory, "result.json");
  write(file, { document: "openapi.json", failOn: "MAJOR", status: 1, output: "API assessment: no score.\n" });
  return file;
}

/** Stands in for GitHub: answers with these pull requests and comments, and records what is asked and written. */
function gitHub({ pullRequests = [], comments = [] }) {
  const calls = [];
  const record = (name, data) => async (request) => {
    calls.push({ name, ...request });
    return { data };
  };
  const rest = {
    pulls: { list: record("list", pullRequests) },
    issues: {
      listComments: record("listComments", comments),
      createComment: record("create"),
      updateComment: record("update"),
    },
  };
  const paginate = async (method, request) => (await method(request)).data;
  return { rest, paginate, calls, written: () => calls.filter(({ name }) => ["create", "update"].includes(name)) };
}

function notices() {
  const messages = [];
  return { messages, notice: (message) => messages.push(message) };
}

test("after CI, the comment goes to the pull request of the branch that was checked", async (context) => {
  const github = gitHub({ pullRequests: AT_COMMIT });
  await comment({ github, context: AFTER_CI, core: notices(), resultFile: resultFile(context) });
  assert.equal(github.calls[0].head, "contributor:orders");
  const [created] = github.written();
  assert.equal(created.name, "create");
  assert.equal(created.issue_number, 6);
  assert.ok(created.body.startsWith(MARKER));
  assert.match(created.body, /actions\/runs\/7/);
});

test("in CI itself, the comment goes to the pull request of the event", async (context) => {
  const github = gitHub({});
  await comment({ github, context: IN_CI, core: notices(), resultFile: resultFile(context) });
  const [created] = github.written();
  assert.equal(created.issue_number, 8);
  assert.match(created.body, /acme\/shop\/actions\/runs\/9/);
});

test("a second run updates the comment of the first", async (context) => {
  const comments = [
    { id: 1, user: { type: "User" }, body: "Looks good" },
    { id: 2, user: { type: "Bot" }, body: `${MARKER}\nold` },
  ];
  const github = gitHub({ comments });
  await comment({ github, context: IN_CI, core: notices(), resultFile: resultFile(context) });
  assert.deepEqual(github.written().map(({ name, comment_id }) => [name, comment_id]), [["update", 2]]);
});

test("a person's comment is never overwritten, even with the marker in it", async (context) => {
  const github = gitHub({ comments: [{ id: 1, user: { type: "User" }, body: `${MARKER}\nmine` }] });
  await comment({ github, context: IN_CI, core: notices(), resultFile: resultFile(context) });
  assert.equal(github.written()[0].name, "create");
});

test("a result for an older commit does not replace a newer one", async (context) => {
  const github = gitHub({ pullRequests: [{ number: 6, head: { sha: "newer" } }] });
  const core = notices();
  await comment({ github, context: AFTER_CI, core, resultFile: resultFile(context) });
  assert.deepEqual(github.written(), []);
  assert.equal(core.messages.length, 1);
});

test("a build that stopped before the check posts nothing and says so", async () => {
  const github = gitHub({ pullRequests: AT_COMMIT });
  const core = notices();
  await comment({ github, context: AFTER_CI, core, resultFile: "no-such-result.json" });
  assert.deepEqual(github.calls, []);
  assert.match(core.messages[0], /no-such-result\.json/);
});

test("a push without a pull request posts nothing", async (context) => {
  const github = gitHub({});
  const push = { ...BASE, eventName: "push", payload: {} };
  await comment({ github, context: push, core: notices(), resultFile: resultFile(context) });
  assert.deepEqual(github.calls, []);
});
