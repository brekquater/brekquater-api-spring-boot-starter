---
title: "BQ-DES-023: JSON success response is an object"
description: "A JSON success response is an object, not an array or a primitive."
slug: /rules/BQ-DES-023
rule_id: BQ-DES-023
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** A `2xx` response with a JSON body, whose schema is written in place, is an object. A top-level array or primitive is reported. A body offered as `*/*` or `application/*`, which springdoc writes when `produces` is not set, is checked for arrays only, because it may be plain text. A schema that is a `$ref` is not followed.

## Why it matters when you scale

A top-level array cannot grow a field for a total or a next page without breaking every client. This sits next to [BQ-DES-001](BQ-DES-001.md), which asks a collection to be paginated: a `List<T>` can break both.

## Example

Fails:

```yaml
/orders:
  get:
    responses:
      '200':
        description: OK
        content:
          application/json:
            schema: {type: array, items: {type: string}}
```

Passes:

```yaml
/orders:
  get:
    responses:
      '200':
        description: OK
        content:
          application/json:
            schema:
              type: object
              properties:
                items: {type: array, items: {type: string}}
```

## How to fix it in Spring

Return a record that holds the list, or Spring Data's `PagedModel`:

```java
record OrderPage(List<Order> items, int total) {}
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DES-023"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-023]
```

## Based on

- Zalando RESTful API Guidelines, rule [110](https://opensource.zalando.com/restful-api-guidelines/#110) (CC-BY 4.0): always return JSON objects as top-level data structures.

The wording and the implementation of this rule are original.
