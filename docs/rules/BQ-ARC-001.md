---
title: "BQ-ARC-001: Architecture tests pass"
description: "No ArchUnit or Spring Modulith rule is broken. Each architecture test that passed or broke a rule is a target."
slug: /rules/BQ-ARC-001
rule_id: BQ-ARC-001
severity: MAJOR
category: ARCHITECTURE
reads: TEST_RESULTS
---

**Checks:** No ArchUnit or Spring Modulith rule is broken. Each architecture test that passed or broke a rule is a target.

**Reads:** `TEST-*.xml` files in `target/surefire-reports` and `target/failsafe-reports`. See [reports](../reports.md#architecture-tests-archunit-and-spring-modulith).

## Why it matters when you scale

An architecture rule is the team's decision about which code may depend on which. Once one violation is tolerated, the next ones copy it, and modules that could be changed or split on their own can no longer be.

## What is recognised

- A broken rule: a failure with ArchUnit's `Architecture Violation [Priority:` message, as Surefire, Failsafe or Gradle write it, in a test of any name, or Spring Modulith's `Violations` error. [BQ-TST-003](BQ-TST-003.md) does not report these again.
- A test that passed: only in a class whose name ends with `ArchitectureTest`, `ArchitectureTests`, `ArchTest`, `ArchTests`, `ArchUnitTest`, `ArchUnitTests`, `ModularityTest`, `ModularityTests`, `ArchitectureIT` or `ModularityIT`, or in a class nested in one. The report does not otherwise show that a passing test checked architecture. A Spring Modulith `@ApplicationModuleTest` class, often named like `OrdersModuleTests`, does not count: it mostly tests behaviour. Keep a `ModularityTests` class that calls `ApplicationModules.of(...).verify()`.

## What the report cannot show

Violations that ArchUnit freezes (`FreezingArchRule`) or ignores (`archunit_ignore_patterns.txt`) pass, and a rule marked `@ArchIgnore` is skipped. The rule shows that your own architecture tests pass, not how good they are.

## Example

Fails:

```java
@AnalyzeClasses(packages = "com.example")
class ArchitectureTest {
    @ArchTest
    static final ArchRule billingStaysOutOfOrders = noClasses().that().resideInAPackage("..billing..")
            .should().dependOnClassesThat().resideInAPackage("..orders..");
}
```

while a class in `billing` uses one in `orders`. The finding is at `ArchitectureTest#billingStaysOutOfOrders`.

Passes: the same test when no class in `billing` depends on `orders`.

## How to fix it in Spring

Remove the dependency the rule forbids, for example by publishing an application event instead of calling into the other module. If the design changed on purpose, change the rule.

## How to suppress it

These findings come from a build report, not from the OpenAPI document, so `x-brekquater-ignore` does not apply. Turn the rule off for the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ARC-001]
```

Broken architecture tests are then reported nowhere, because [BQ-TST-003](BQ-TST-003.md) leaves them to this rule. Likewise, lowering this rule to `INFO` takes them out of the score.

## Based on

- The [ArchUnit user guide](https://www.archunit.org/userguide/html/000_Index.html).
- [Verifying application module structure](https://docs.spring.io/spring-modulith/reference/verification.html) in the Spring Modulith reference.

The wording and the implementation of this rule are original.
