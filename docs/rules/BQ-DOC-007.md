---
title: "BQ-DOC-007: JSON body has an example"
description: "Request and response bodies in JSON show an example. Listed, not scored."
slug: /rules/BQ-DOC-007
rule_id: BQ-DOC-007
severity: INFO
category: DOCUMENTATION
reads: OPENAPI
---

**Checks:** Every JSON request or response body with a schema shows an example: on the media type, on the schema, or on at least one property of the schema or that property's items. `$ref` to `components/schemas`, composition, array items and map values are followed; the properties of nested objects are not. A body offered as `*/*` counts as JSON. A body that is a bare string is not checked, because springdoc documents text and file downloads that way. An `application/problem+json` body is not checked either: its standard members come from [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457), and an application cannot put an example on Spring's `ProblemDetail` class. The whole body is skipped, so your own extension members are not checked. Only presence is checked; [BQ-DOC-009](BQ-DOC-009.md) and [BQ-DOC-010](BQ-DOC-010.md) check that examples fit. The finding is listed and does not change the score.

## Why it matters when you scale

An example shows formats and typical values that a schema leaves open, and mock servers and generated documentation use it.

## Example

Fails:

```yaml
paths:
  /orders/{id}:
    get:
      responses:
        '200':
          description: OK
          content:
            application/json:
              schema:
                properties:
                  id: {type: string}
```

Passes:

```yaml
paths:
  /orders/{id}:
    get:
      responses:
        '200':
          description: OK
          content:
            application/json:
              schema:
                properties:
                  id: {type: string, examples: ['1001']}
```

## How to fix it in Spring

Put examples on the fields of the body class:

```java
record Order(@Schema(example = "1001") String id) {}
```

For a class you cannot annotate, add an `@ExampleObject` to the `@Content` of the response.

A `ProblemDetail` body documented as `*/*` is still reported. Declare it as `application/problem+json`, as [BQ-ERR-002](BQ-ERR-002.md) asks.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DOC-007"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DOC-007]
```

## Based on

- [OpenAPI Specification 3.1](https://spec.openapis.org/oas/v3.1.0) (Media Type Object and Schema Object, `example` and `examples`)
- [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (Problem Details for HTTP APIs)

The wording and the implementation of this rule are original.
