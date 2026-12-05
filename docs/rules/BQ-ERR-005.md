---
title: "BQ-ERR-005: Operation with a path parameter documents 404"
description: "Every operation on a path with a parameter documents 404. Listed, not scored."
slug: /rules/BQ-ERR-005
rule_id: BQ-ERR-005
severity: INFO
category: ERRORS
reads: OPENAPI
---

**Checks:** Every operation on a path with a parameter, such as `/orders/{id}`, documents `404`, `4XX` or `default`. The finding is listed and does not change the score.

## Why it matters when you scale

A path parameter names a thing that may not exist. Clients need to know that this is answered with `404` and not with an empty `200`.

## Example

Fails:

```yaml
paths:
  /orders/{id}:
    get:
      responses:
        '200': {description: OK}
```

Passes:

```yaml
paths:
  /orders/{id}:
    get:
      responses:
        '404': {description: Not Found}
```

## How to fix it in Spring

```java
@ApiResponse(responseCode = "404", description = "Order not found")
@GetMapping("/orders/{id}")
@ResponseStatus(HttpStatus.OK)
Order findOrder(@PathVariable String id) { ... }
```

`@ResponseStatus(HttpStatus.OK)` is needed next to it, otherwise `@ApiResponse` replaces the `200` springdoc documents by default.

A handler in a `@RestControllerAdvice` class with `@ResponseStatus(HttpStatus.NOT_FOUND)` does it for every operation.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-ERR-005"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ERR-005]
```

## Based on

- Zalando RESTful API Guidelines, rule 151, ["MUST specify success and error responses"](https://opensource.zalando.com/restful-api-guidelines/#151) (CC-BY 4.0).

The wording and the implementation of this rule are original.
