// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

"use strict";

const fs = require("node:fs");
const path = require("node:path");
const { render, write } = require("./result.js");

/** Writes the result file of the check that just ran, and shows the same result on the workflow run's page. */
async function report({ context, core, environment }) {
  const result = {
    document: environment.DOCUMENT,
    failOn: environment.FAIL_ON,
    status: Number(environment.STATUS),
    output: fs.readFileSync(path.join(environment.DIRECTORY, "output.txt"), "utf8"),
  };
  const file = path.join(environment.DIRECTORY, "result.json");
  write(file, result);
  core.setOutput("result-file", file);
  await core.summary.addRaw(render(result, source(context))).write();
}

// On a pull request, context.sha is a merge commit that GitHub made, which nobody would recognise.
function source({ payload, sha, serverUrl, repo, runId }) {
  const commit = payload.pull_request?.head.sha ?? sha;
  const repository = `${serverUrl}/${repo.owner}/${repo.repo}`;
  return { commit, commitUrl: `${repository}/commit/${commit}`, logUrl: `${repository}/actions/runs/${runId}` };
}

module.exports = { report };
