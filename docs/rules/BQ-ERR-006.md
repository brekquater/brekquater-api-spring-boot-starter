---
title: "BQ-ERR-006: Success body has no error fields"
description: "A 2xx body defines no field such as errorCode or success. Listed, not scored."
slug: /rules/BQ-ERR-006
rule_id: BQ-ERR-006
severity: INFO
category: ERRORS
reads: OPENAPI
---

**Checks:** The JSON body of a `2xx` response defines no property `error`, `errorCode`, `errorMessage` or `success`, in any case style. `$ref` and composition of the schema are followed; nested objects are not. A body offered as `*/*` counts as JSON. A response shared through `$ref` to `components/responses` is not checked. This is a guess from names, so the finding is listed and does not change the score.

## Why it matters when you scale

A failure sent with `200` looks like a success to caches, retries, monitoring and any client that checks only the status.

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
                  errorCode: {type: string}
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
                  status: {type: string}
```

## How to fix it in Spring

Return data on success, and let an exception handler send failures with their status:

```java
@ExceptionHandler(OrderNotFoundException.class)
@ResponseStatus(HttpStatus.NOT_FOUND)
ProblemDetail notFound(OrderNotFoundException exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
}
```

If the field is real data, such as the last error of a job, suppress the finding.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-ERR-006"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ERR-006]
```

## Based on

- Bogner, Kotstein and Pfaff, ["Do RESTful API Design Rules Have an Impact on the Understandability of Web APIs?"](https://arxiv.org/abs/2305.07346), Empirical Software Engineering 28, 2023 (rule NoRC200Error).

The wording and the implementation of this rule are original.
