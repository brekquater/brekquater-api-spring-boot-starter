---
title: "BQ-SEC-018: No major security problem from static analysis"
description: "The SARIF reports of your static analysis tools hold no security result that scores 7.0 or more, or that is an error or warning without a score."
slug: /rules/BQ-SEC-018
rule_id: BQ-SEC-018
severity: MAJOR
category: SECURITY
reads: STATIC_ANALYSIS
---

**Checks:** The static analysis reports of your build hold no security result that scores **7.0 or more**, or, without a score, has SARIF level **error** or **warning**.

**Reads:** SARIF 2.1.0 files written by SpotBugs with Find Security Bugs, PMD, Semgrep, Trivy or another tool. See [reports](../reports.md#static-analysis-sarif).

## Why it matters when you scale

Injection, a key in the source or a broken cipher is found by reading the code, long before anyone attacks the running API. As more people change a codebase, a warning that nobody reads is how such a problem ships.

A result counts as a security problem when the tool says so: its rule is tagged `security` (in any case), or has a `security-severity` score above 0 and at most 10. A link to a CWE weakness alone does not count, because tools also link ordinary bugs to one. The score, when there is one, decides which of the three rules reports the result:

| The tool's rule | [BQ-SEC-018](BQ-SEC-018.md), major | [BQ-SEC-019](BQ-SEC-019.md), minor | [BQ-SEC-020](BQ-SEC-020.md), listed only |
|---|---|---|---|
| has a score | 7.0 or more | 4.0 to below 7.0 | below 4.0 |
| has no score | level `error` or `warning` | never | level `note` |

Without a score, warnings count as major because Find Security Bugs reports even SQL injection as a warning. The rule applies only when it has something to report: a report does not say reliably whether any security check ran, so a clean one never raises the Security score.

## Example

Fails, in SARIF:

```json
{"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "SpotBugs", "rules": [
  {"id": "SQL_INJECTION_JDBC", "properties": {"tags": ["SECURITY"]}}
]}}, "results": [
  {"ruleId": "SQL_INJECTION_JDBC", "level": "warning", "message": {"text": "Potential JDBC Injection"},
   "locations": [{"physicalLocation": {"artifactLocation": {"uri": "com/example/Orders.java"}, "region": {"startLine": 12}}}]}
]}]}
```

Passes: the rule does not apply when no report holds such a result.

Each finding names the tool, its rule and its message, and points at the file and line. The rule as a whole fails, however many results there are. The same results are left out of the [code quality rules](BQ-QUA-001.md).

## How to fix it in Spring

Fix the code the finding points at; its remediation links to the tool's page about the rule when the report gives one. For SQL, bind values as parameters with `JdbcClient` or a Spring Data query method instead of joining strings. Keep keys and passwords out of the code and pass them in as configuration. Then run the tool again, so the report is current.

## How to suppress it

Suppress a single result, or turn off one of the tool's rules, in the tool itself, for example with `@SuppressFBWarnings`, `@SuppressWarnings` for PMD, or a `nosemgrep` comment. `x-brekquater-ignore` does not apply, because these findings are not in the OpenAPI document.

To turn the rule off for the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-018]
```

## Based on

- OASIS [Static Analysis Results Interchange Format (SARIF) 2.1.0](https://docs.oasis-open.org/sarif/sarif/v2.1.0/sarif-v2.1.0.html), the tags and `level` of a result.
- GitHub [SARIF support for code scanning](https://docs.github.com/en/code-security/reference/code-scanning/sarif-files/sarif-support-for-code-scanning), the `security-severity` score and its bands.

The wording and the implementation of this rule are original.
