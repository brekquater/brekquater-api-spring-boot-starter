---
title: "BQ-DOC-005: Parameter has a description"
description: "Every parameter of an operation says what it means."
slug: /rules/BQ-DOC-005
rule_id: BQ-DOC-005
severity: MINOR
category: DOCUMENTATION
reads: OPENAPI
---

**Checks:** Every parameter of an operation, including those its path declares for all operations, has a description that is not blank. One finding per operation names the parameters without one.

## Why it matters when you scale

A name and a type do not say the unit, the default or what leaving the parameter out does, so every new client asks, or guesses.

## Example

Fails:

```yaml
paths:
  /orders:
    get:
      parameters:
        - {name: size, in: query, schema: {type: integer}}
```

Passes:

```yaml
paths:
  /orders:
    get:
      parameters:
        - {name: size, in: query, description: Orders per page, schema: {type: integer}}
```

## How to fix it in Spring

```java
@GetMapping("/orders")
List<Order> list(@Parameter(description = "Orders per page") @RequestParam(defaultValue = "20") int size) {
    return service.list(size);
}
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DOC-005"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DOC-005]
```

## Based on

- [Spectral OpenAPI ruleset](https://docs.stoplight.io/docs/spectral/4dec24461f3af-open-api-rules) (rule `oas3-parameter-description`)

The wording and the implementation of this rule are original.
