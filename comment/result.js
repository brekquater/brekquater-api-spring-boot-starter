// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

"use strict";

const fs = require("node:fs");

const PASSED = 0;
const NOT_CHECKED = 2;
// GitHub refuses a comment of more than 65,536 characters, and the table needs some of them.
const LONGEST_OUTPUT = 60_000;
const SCORE = /^API assessment: score (\d{1,3}) of 100, grade ([A-F])\.$/m;
const SEVERITIES = ["BLOCKER", "MAJOR", "MINOR"];
const SITE = "https://starter.brekquater.com/api/";
// Comments already posted load these files, so they must stay at this address. The name beside the logo says the same
// in words, so the image needs no text of its own.
const LOGO =
  `<a href="${SITE}"><picture>` +
  `<source media="(prefers-color-scheme: dark)" srcset="${SITE}img/logo-symbol-ivory.webp">` +
  `<img src="${SITE}img/logo-symbol.webp" alt="" height="24"></picture></a>`;

/** Writes what one check said, for render() here or in a later workflow. */
function write(file, { document, failOn, status, output }) {
  fs.writeFileSync(file, JSON.stringify({ document, failOn, status, output }));
}

/** Reads a result file, or returns undefined when the check never got as far as writing one. */
function read(file) {
  return fs.existsSync(file) ? JSON.parse(fs.readFileSync(file, "utf8")) : undefined;
}

/**
 * Describes a result in Markdown. The result may come from a pull request's own build, so nothing in it may become
 * markup, a mention or a link. The commit and the log come from GitHub, not from the result.
 */
function render(result, { commit, commitUrl, logUrl }) {
  const score = SCORE.exec(String(result.output));
  const check = verdict(result);
  return [
    `### ${LOGO} [Brekquater API check](${SITE})${score ? `: ${score[1]} of 100, grade ${score[2]}` : ""} ${check.icon}`,
    "",
    "| Name | Result |",
    "|---|---|",
    `| 🔨 Latest commit | [\`${commit.slice(0, 7)}\`](${commitUrl}) |`,
    `| 📄 Document | ${code(result.document)} |`,
    `| 🚦 Check | ${check.text} |`,
    `| 🔍 Full log | [Workflow run](${logUrl}) |`,
    "",
    "<details>",
    "<summary>Findings and fixes</summary>",
    "",
    "```text",
    fenced(String(result.output)),
    "```",
    "",
    "</details>",
    "",
  ].join("\n");
}

function verdict({ status, failOn }) {
  const severity = String(failOn).toUpperCase();
  if (status === PASSED) {
    return SEVERITIES.includes(severity)
      ? { icon: "✅", text: `Passed at \`${severity}\`` }
      : { icon: "ℹ️", text: "Findings are reported only" };
  }
  if (status === NOT_CHECKED || !SEVERITIES.includes(severity)) {
    return { icon: "⚠️", text: "Not checked, see the message below" };
  }
  return { icon: "⚠️", text: `Failed at \`${severity}\`` };
}

// A backtick, a pipe or a line break would end the code span or the table cell.
function code(text) {
  return `\`${String(text).replace(/[`|\r\n]/g, " ").slice(0, 200)}\``;
}

// Three backticks would end the block, and what follows them would be read as Markdown.
function fenced(output) {
  const text = output.trimEnd().replace(/`{3,}/g, "``");
  return text.length <= LONGEST_OUTPUT
    ? text
    : `${text.slice(0, LONGEST_OUTPUT)}\n... cut here; the full log has the rest.`;
}

module.exports = { write, read, render };
