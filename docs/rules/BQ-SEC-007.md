---
title: "BQ-SEC-007: Request array has maxItems"
description: "Lists a client sends declare their longest length. Listed, not scored."
slug: /rules/BQ-SEC-007
rule_id: BQ-SEC-007
severity: INFO
category: SECURITY
reads: OPENAPI
---

**Checks:** Every array a client can send declares `maxItems`. Schemas of parameters and request bodies are checked, and every named schema they refer to; responses are not. A schema shared by requests and responses is checked, also for properties marked `readOnly`. Schemas written inside parameters shared through `components/parameters` are not checked. The finding is listed and does not change the score or the security rating.

## Why it matters when you scale

A request with a million entries costs the sender little and the server memory, time and database work.

## Example

Fails:

```yaml
type: object
properties:
  lines: {type: array, items: {type: integer}}
```

Passes:

```yaml
type: object
properties:
  lines: {type: array, maxItems: 100, items: {type: integer}}
```

## How to fix it in Spring

springdoc writes `maxItems` from `@Size`, and `@Valid` makes Spring enforce it:

```java
record NewOrder(@Size(max = 100) List<Integer> lines) {}

@PostMapping("/orders")
void place(@Valid @RequestBody NewOrder order) {}
```

Validation needs `spring-boot-starter-validation`.

## How to suppress it

A finding on a schema written in one operation is covered by `x-brekquater-ignore` with the value `["BQ-SEC-007"]` on that operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or request body, or on a path parameter, is not; disable the rule for the whole application, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-007]
```

## Based on

- [OWASP API4:2023 Unrestricted Resource Consumption](https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/)

The wording and the implementation of this rule are original.
