---
title: "BQ-ERR-004: Operation with input documents 400 or 422"
description: "Every operation that takes a parameter or a request body documents how it rejects bad input."
slug: /rules/BQ-ERR-004
rule_id: BQ-ERR-004
severity: MINOR
category: ERRORS
reads: OPENAPI
---

**Checks:** Every operation with a parameter or a request body documents `400`, `422`, `4XX` or `default`.

## Why it matters when you scale

Where there is input, there is invalid input. If the document does not say how it is rejected, each client finds out in production and handles it its own way.

## Example

Fails:

```yaml
paths:
  /orders:
    post:
      requestBody: {content: {application/json: {}}}
      responses:
        '201': {description: Created}
```

Passes:

```yaml
paths:
  /orders:
    post:
      requestBody: {content: {application/json: {}}}
      responses:
        '400': {description: Bad Request}
```

## How to fix it in Spring

springdoc reads `@RestControllerAdvice` classes and adds their statuses to every operation:

```java
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ProblemDetail invalid(MethodArgumentNotValidException exception) {
        return ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    }
}
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-ERR-004"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ERR-004]
```

## Based on

- [Spectral OWASP ruleset](https://github.com/stoplightio/spectral-owasp-ruleset) (MIT), rule `owasp:api8:2023-define-error-validation`.

The wording and the implementation of this rule are original.
