---
title: "BQ-ARC-002: The project has an architecture test"
description: "The test reports include at least one architecture test. The project is the single target."
slug: /rules/BQ-ARC-002
rule_id: BQ-ARC-002
severity: INFO
category: ARCHITECTURE
reads: TEST_RESULTS
---

**Checks:** The test reports include at least one architecture test. The project is the single target.

**Reads:** `TEST-*.xml` files in `target/surefire-reports` and `target/failsafe-reports`. See [reports](../reports.md#architecture-tests-archunit-and-spring-modulith).

## Why it matters when you scale

Package boundaries that no test checks erode one convenient import at a time. A first rule, such as "no cycles between packages", costs a few lines.

This rule is listed only: it never changes the score.

## Example

Fails: test reports in which no test broke an architecture rule and no class has a name that [BQ-ARC-001](BQ-ARC-001.md#what-is-recognised) recognises.

Passes:

```java
class ModularityTests {
    @Test
    void modulesAreSound() {
        ApplicationModules.of(Application.class).verify();
    }
}
```

## How to fix it in Spring

Add an ArchUnit (`com.tngtech.archunit:archunit-junit5`) or Spring Modulith test in a class with a recognised name. If you already have one under another name, rename the class.


## How to suppress it

These findings come from a build report, not from the OpenAPI document, so `x-brekquater-ignore` does not apply. Turn the rule off for the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ARC-002]
```

## Based on

- The [ArchUnit user guide](https://www.archunit.org/userguide/html/000_Index.html).
- [Verifying application module structure](https://docs.spring.io/spring-modulith/reference/verification.html) in the Spring Modulith reference.

The wording and the implementation of this rule are original.
