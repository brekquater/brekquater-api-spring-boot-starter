---
title: "BQ-QUA-001: No error from static analysis"
description: "The SARIF reports of your static analysis tools hold no result of level error."
slug: /rules/BQ-QUA-001
rule_id: BQ-QUA-001
severity: MAJOR
category: CODE_QUALITY
reads: STATIC_ANALYSIS
---

**Checks:** The static analysis reports of your build hold no result of SARIF level **error**.

**Reads:** SARIF 2.1.0 files written by PMD, SpotBugs, Checkstyle or another tool. See [reports](../reports.md#static-analysis-sarif).

Security results are not counted here; [BQ-SEC-018](BQ-SEC-018.md) to [BQ-SEC-020](BQ-SEC-020.md) report them.

## Why it matters when you scale

A tool reports an error when it is sure enough, and the problem serious enough, that the code should not ship as it is: a likely null dereference, a resource that is never closed, an exception that is swallowed. As a codebase grows, nobody reads every report, so these are the ones to keep at zero.

The starter does not analyse your code and runs no tool: it reads the reports your build already wrote. When no report is found, this rule is skipped and the response says how to produce one. Which level a problem has is decided by the tool and your configuration of it.

## Example

Fails, in SARIF:

```json
{"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "SpotBugs"}}, "results": [
  {"ruleId": "NP_NULL_ON_SOME_PATH", "level": "error", "message": {"text": "Possible null pointer dereference."},
   "locations": [{"physicalLocation": {"artifactLocation": {"uri": "com/example/Orders.java"}, "region": {"startLine": 12}}}]}
]}]}
```

Passes: reports with no result of this level, including a scan that found nothing.

Each finding names the tool, its rule and its message, and points at the file and line. The rule as a whole passes or fails, however many errors there are.

## How to fix it in Spring

Fix the code the finding points at; its remediation links to the tool's page about the rule when the report gives one. Then run the tool again, so the report is current.

## How to suppress it

Suppress a single result, or turn off one of the tool's rules, in the tool itself: `@SuppressWarnings` or a ruleset for PMD, `@SuppressFBWarnings` or an exclude filter for SpotBugs, a suppression filter for Checkstyle. `x-brekquater-ignore` does not apply, because these findings are not in the OpenAPI document.

To turn the rule off for the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-QUA-001]
```

## Based on

- OASIS [Static Analysis Results Interchange Format (SARIF) 2.1.0](https://docs.oasis-open.org/sarif/sarif/v2.1.0/sarif-v2.1.0.html), the meaning of the `level` of a result.

The wording and the implementation of this rule are original.
