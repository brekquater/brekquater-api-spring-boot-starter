---
title: "BQ-ERR-003: Secured operation documents 401"
description: "Every operation that needs authentication documents a 401 response."
slug: /rules/BQ-ERR-003
rule_id: BQ-ERR-003
severity: MINOR
category: ERRORS
reads: OPENAPI
---

**Checks:** Every operation that needs authentication documents `401`, `4XX` or `default`. An operation needs it when its own `security`, or else the document's, is not empty and has no empty entry, and it is not marked `x-brekquater-public: true`.

## Why it matters when you scale

A credential expires or is missing sooner or later. A client that does not know the operation answers `401` cannot tell that it should sign in again, and treats it as an unknown failure.

## Example

Fails:

```yaml
paths:
  /orders:
    get:
      security: [{bearer: []}]
      responses:
        '200': {description: OK}
```

Passes:

```yaml
paths:
  /orders:
    get:
      security: [{bearer: []}]
      responses:
        '401': {description: Unauthorized}
```

## How to fix it in Spring

springdoc does not add `401` for a secured operation. Add it to the document in one place:

```java
@Bean
OpenApiCustomizer documentsMissingCredentials() {
    return document -> document.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .forEach(operation -> operation.getResponses()
                    .computeIfAbsent("401", code -> new ApiResponse().description("No valid credential")));
}
```

A `401` that an operation already documents is kept. If only some operations are secured, filter them.

An `@ApiResponse` annotation works too, but with springdoc 3.2.1 it replaces the `200` that a method without `@ResponseStatus` gets by default. Add `@ResponseStatus(HttpStatus.OK)` to such a method.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-ERR-003"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ERR-003]
```

## Based on

- [Spectral OWASP ruleset](https://github.com/stoplightio/spectral-owasp-ruleset) (MIT), rule `owasp:api8:2023-define-error-responses-401`.
- Bogner, Kotstein and Pfaff, ["Do RESTful API Design Rules Have an Impact on the Understandability of Web APIs?"](https://arxiv.org/abs/2305.07346), Empirical Software Engineering 28, 2023 (rule RC401).

The wording and the implementation of this rule are original.
