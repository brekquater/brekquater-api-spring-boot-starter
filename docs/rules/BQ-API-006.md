---
title: "BQ-API-006: Path parameters match the template"
description: "Every {name} in a path has a path parameter, and every path parameter is in the path."
slug: /rules/BQ-API-006
rule_id: BQ-API-006
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** Every `{name}` in a path has a `path` parameter of that name on the operation or on the path item, and every `path` parameter is a `{name}` in the path. Each finding names the missing or extra parameter.

## Why it matters when you scale

OpenAPI requires both directions. A template without a parameter has no type or description, so a generated client cannot build the URL; a parameter that is not in the path is never sent. springdoc leaves out a `@PathVariable` marked hidden, which is the usual cause.

## Example

Fails:

```yaml
/orders/{id}:
  get:
    responses: {'200': {description: OK}}
```

Passes:

```yaml
/orders/{id}:
  get:
    parameters: [{name: id, in: path, required: true, schema: {type: string}}]
    responses: {'200': {description: OK}}
```

## How to fix it in Spring

Declare the variable and do not hide it:

```java
@GetMapping("/orders/{id}")
Order find(@PathVariable String id) { ... }
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-API-006"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-API-006]
```

## Based on

- OpenAPI Specification 3.1.0, [Parameter Object](https://spec.openapis.org/oas/v3.1.0#parameter-object): a path parameter is required and matches a template expression of the path.
- Spectral `oas3` ruleset, rule `path-params` (Apache-2.0): the same check, cited as prior art.

The wording and the implementation of this rule are original.
