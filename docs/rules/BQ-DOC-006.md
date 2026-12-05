---
title: "BQ-DOC-006: Tag is not the generated name"
description: "Operations are not grouped under names such as orders-controller."
slug: /rules/BQ-DOC-006
rule_id: BQ-DOC-006
severity: MINOR
category: DOCUMENTATION
reads: OPENAPI
---

**Checks:** No tag of an operation ends in `-controller`, in any letter case. springdoc derives such a tag from the Java class when you write none.

## Why it matters when you scale

Tags are the table of contents of the API. A class name tells readers how the code is organised, and it changes when the code is refactored.

## Example

Fails:

```yaml
paths:
  /orders:
    get:
      tags: [orders-controller]
```

Passes:

```yaml
paths:
  /orders:
    get:
      tags: [Orders]
```

## How to fix it in Spring

```java
@Tag(name = "Orders", description = "Placing and finding orders")
@RestController
class OrdersController {}
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DOC-006"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DOC-006]
```

## Based on

- [OpenAPI Specification 3.1](https://spec.openapis.org/oas/v3.1.0) (Operation Object, `tags`)
- [springdoc-openapi](https://springdoc.org/)

The wording and the implementation of this rule are original.
