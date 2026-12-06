---
title: "BQ-ERR-007: 429 says when to retry"
description: "A documented 429 response declares Retry-After or a rate limit header."
slug: /rules/BQ-ERR-007
rule_id: BQ-ERR-007
severity: MINOR
category: ERRORS
reads: OPENAPI
---

**Checks:** When an operation documents a `429` response, that response declares a header named `Retry-After`, `RateLimit*` or `X-RateLimit-*` (any case). Operations without a `429` are not checked.

## Why it matters when you scale

A client that is told to slow down but not for how long retries at once, which makes the overload worse. The header is how a server shares the wait. springdoc writes response headers only when `@ApiResponse(headers = ...)` lists them.

## Example

Fails:

```yaml
/orders:
  get:
    responses:
      '429': {description: Too many requests}
```

Passes:

```yaml
/orders:
  get:
    responses:
      '429':
        description: Too many requests
        headers: {Retry-After: {schema: {type: integer}}}
```

## How to fix it in Spring

List the header on the response, and send it from the handler or the gateway:

```java
@ApiResponse(responseCode = "429", description = "Too many requests",
        headers = @Header(name = "Retry-After", schema = @Schema(type = "integer")))
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-ERR-007"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ERR-007]
```

## Based on

- RFC 6585, [section 4](https://www.rfc-editor.org/rfc/rfc6585#section-4): a 429 response may include `Retry-After`.
- Zalando RESTful API Guidelines, rule [153](https://opensource.zalando.com/restful-api-guidelines/#153) (CC-BY 4.0): use code 429 with headers for rate limits.

The wording and the implementation of this rule are original.
