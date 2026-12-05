---
title: "BQ-SEC-008: Request string has maxLength"
description: "Strings a client sends declare their longest length. Listed, not scored."
slug: /rules/BQ-SEC-008
rule_id: BQ-SEC-008
severity: INFO
category: SECURITY
reads: OPENAPI
---

**Checks:** Every string a client can send declares `maxLength`, unless it has `enum`, `const` or `format`. A `pattern` alone does not count. Schemas of parameters and request bodies are checked, and every named schema they refer to; responses are not. A schema shared by requests and responses is checked, also for properties marked `readOnly`. Parameters and bodies shared through `components/parameters` or `components/requestBodies` are not checked. The finding is listed and does not change the score or the security rating.

## Why it matters when you scale

An unlimited string reaches parsers, regular expressions, logs and database columns at whatever length the caller chooses.

## Example

Fails:

```yaml
type: object
properties:
  note: {type: string}
```

Passes:

```yaml
type: object
properties:
  note: {type: string, maxLength: 500}
```

## How to fix it in Spring

springdoc writes `maxLength` from `@Size`, and `@Valid` makes Spring enforce it:

```java
record NewOrder(@Size(max = 500) String note) {}

@PostMapping("/orders")
void place(@Valid @RequestBody NewOrder order) {}
```

Validation needs `spring-boot-starter-validation`.

## How to suppress it

A finding on a schema written in one operation is covered by `x-brekquater-ignore` with the value `["BQ-SEC-008"]` on that operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or a path parameter is not; disable the rule for the whole application, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-008]
```

## Based on

- [OWASP API4:2023 Unrestricted Resource Consumption](https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/)

The wording and the implementation of this rule are original.
