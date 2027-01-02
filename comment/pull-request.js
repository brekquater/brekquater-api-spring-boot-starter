// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

"use strict";

const { read, render } = require("./result.js");

const MARKER = "<!-- brekquater-api-check -->";

/** Creates the check's comment on the pull request, or updates the one an earlier run left there. */
async function comment({ github, context, core, resultFile }) {
  const result = read(resultFile);
  if (!result) {
    core.notice(`There is no result file at ${resultFile}, so no comment was posted.`);
    return;
  }
  const run = checkedRun(context);
  const pullRequest = run && (await openPullRequest({ github, context, run }));
  if (!pullRequest) {
    core.notice("No open pull request is at the commit that was checked, so no comment was posted.");
    return;
  }
  await createOrUpdate({ github, context, number: pullRequest.number, body: body(result, run, context) });
}

// Everything here comes from GitHub's event. The result file cannot say where the comment goes.
function checkedRun({ eventName, payload, serverUrl, repo, runId }) {
  if (eventName === "workflow_run") {
    const run = payload.workflow_run;
    const owner = run.head_repository?.owner?.login;
    return owner && { commit: run.head_sha, head: `${owner}:${run.head_branch}`, logUrl: run.html_url };
  }
  if (payload.pull_request) {
    return {
      commit: payload.pull_request.head.sha,
      number: payload.pull_request.number,
      logUrl: `${serverUrl}/${repo.owner}/${repo.repo}/actions/runs/${runId}`,
    };
  }
  return undefined;
}

// A workflow_run event names no pull request when it comes from a fork, so it is found by its branch. The commit must
// match too: a slow run must not replace the result of a newer push.
async function openPullRequest({ github, context, run }) {
  if (run.number) {
    return { number: run.number };
  }
  const { data } = await github.rest.pulls.list({ ...context.repo, state: "open", head: run.head });
  return data.find((pullRequest) => pullRequest.head.sha === run.commit);
}

function body(result, { commit, logUrl }, { serverUrl, repo }) {
  const commitUrl = `${serverUrl}/${repo.owner}/${repo.repo}/commit/${commit}`;
  return `${MARKER}\n${render(result, { commit, commitUrl, logUrl })}`;
}

async function createOrUpdate({ github, context, number, body }) {
  const comments = await github.paginate(github.rest.issues.listComments, {
    ...context.repo,
    issue_number: number,
    per_page: 100,
  });
  // Only a bot's comment: anyone can write the marker, and a person's comment must never be overwritten.
  const earlier = comments.find((entry) => entry.user?.type === "Bot" && entry.body?.startsWith(MARKER));
  if (earlier) {
    await github.rest.issues.updateComment({ ...context.repo, comment_id: earlier.id, body });
  } else {
    await github.rest.issues.createComment({ ...context.repo, issue_number: number, body });
  }
}

module.exports = { comment };
