---
title: "BQ-API-007: Operation documents a success response"
description: "Every operation documents at least one success or redirect response."
slug: /rules/BQ-API-007
rule_id: BQ-API-007
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** Every operation has a response whose key is a `2xx` or `3xx` code or a range such as `2XX`. `default` and error codes do not count.

## Why it matters when you scale

A client reading the document learns what can go wrong but not what a successful call returns. It usually means `@ApiResponses` listed only errors and replaced the `200` that springdoc documents by default.

## Example

Fails:

```yaml
/orders:
  get:
    responses: {'404': {description: Not found}}
```

Passes:

```yaml
/orders:
  get:
    responses: {'200': {description: OK}, '404': {description: Not found}}
```

## How to fix it in Spring

Document the success next to the errors:

```java
@ApiResponses({
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true),
    @ApiResponse(responseCode = "404", description = "No such order")
})
```

The same happens when `@ApiResponse` sits on the controller class, for example to document a `404` for every operation: springdoc then documents no `200` for a method without `@ResponseStatus`. Add `@ResponseStatus(HttpStatus.OK)` to such a method, or the `200` above.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-API-007"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-API-007]
```

## Based on

- Spectral `oas3` ruleset, rule `operation-success-response` (Apache-2.0): the same check, cited as prior art.
- Redocly built-in rule `operation-2xx-response` (MIT): the same check, cited as prior art.

The wording and the implementation of this rule are original.
