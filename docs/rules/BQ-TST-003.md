---
title: "BQ-TST-003: No test fails"
description: "No test case in the Surefire or Failsafe reports failed or ended with an error. Each test that ran is a target; skipped tests are not."
slug: /rules/BQ-TST-003
rule_id: BQ-TST-003
severity: MAJOR
category: TESTING
reads: TEST_RESULTS
---

**Checks:** No test case in the Surefire or Failsafe reports failed or ended with an error. Each test that ran is a target; skipped tests are not.

**Reads:** `TEST-*.xml` files in `target/surefire-reports` and `target/failsafe-reports`. See [reports](../reports.md).

## Why it matters when you scale

A failing test is a known defect, or a test nobody trusts any more. Either way, the suite stops protecting the API, and the next real regression hides among the failures everyone has learned to ignore.

A broken ArchUnit or Spring Modulith rule is reported by [BQ-ARC-001](BQ-ARC-001.md) instead, so it counts once.

A test that failed by reporting the starter's own findings is left out: one whose failure message or stack trace names a rule, such as `BQ-DOC-001`. That covers a test that asserts there are no findings, and a context that strict mode stopped. The findings are in the assessment already, and without this the test would keep failing on its own report from the previous run. A test that fails on a count alone (`expected 0 but was 3`) names no rule and is still reported; assert on the findings themselves.

A test that failed and then passed when Surefire reran it (`flakyFailure`) counts as passed, as Surefire itself counts it.

## Example

Fails:

```xml
<testsuite name="com.example.OrdersControllerTest">
  <testcase name="returnsNotFoundForAnUnknownOrder" classname="com.example.OrdersControllerTest">
    <failure message="Status expected:&lt;404&gt; but was:&lt;500&gt;"/>
  </testcase>
</testsuite>
```

Finding at `com.example.OrdersControllerTest#returnsNotFoundForAnUnknownOrder`.

Passes: the same report without the `failure` element.

## How to fix it in Spring

Fix the test or the code it tests, then run a clean build (`mvn clean verify`), so that no old report is read. A test that is not ready belongs in `@Disabled("reason")`, which the report counts as skipped.

## How to suppress it

These findings come from a build report, not from the OpenAPI document, so `x-brekquater-ignore` does not apply. Turn the rule off for the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-TST-003]
```

## Based on

- The [Surefire XML report format](https://maven.apache.org/surefire/maven-surefire-plugin/xsd/surefire-test-report.xsd), which Surefire and Failsafe share.

The wording and the implementation of this rule are original.
