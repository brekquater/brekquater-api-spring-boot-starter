---
title: "BQ-SEC-022: Request number has a minimum and a maximum"
description: "Numbers a client sends declare their smallest and largest value. Listed, not scored."
slug: /rules/BQ-SEC-022
rule_id: BQ-SEC-022
severity: INFO
category: SECURITY
reads: OPENAPI
---

**Checks:** Every number or integer a client can send, other than an enum, declares both a lower and an upper bound. Path parameters are left out: they name a resource, such as `/orders/{id}`, and one that does not exist gets 404. The finding is listed and does not change the score or the security rating.

## Why it matters when you scale

A quantity of minus one, or of two billion, reaches the database and the arithmetic behind it unless something stops it at the door.

## Example

Fails:

```yaml
type: object
properties:
  quantity: {type: integer}
```

Passes:

```yaml
type: object
properties:
  quantity: {type: integer, minimum: 1, maximum: 1000}
```

## How to fix it in Spring

```java
record NewOrder(@Min(1) @Max(1000) int quantity) {}

@PostMapping("/orders")
void place(@Valid @RequestBody NewOrder order) {}
```

Validation needs `spring-boot-starter-validation`.

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-SEC-022"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-022]
```

## Based on

- [OWASP API4:2023 Unrestricted Resource Consumption](https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/)

The wording and the implementation of this rule are original.
