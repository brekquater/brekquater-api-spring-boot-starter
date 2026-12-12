---
title: "BQ-SEC-021: Page size has a maximum"
description: "The parameter that chooses the page size declares its largest value."
slug: /rules/BQ-SEC-021
rule_id: BQ-SEC-021
severity: MINOR
category: SECURITY
reads: OPENAPI
---

**Checks:** Every `GET` query parameter named `size`, `pageSize`, `perPage` or `limit` (in any case, with or without `_` or `-`) declares `maximum` or `exclusiveMaximum`. A parameter whose schema is a `$ref` is taken to be bounded.

## Why it matters when you scale

Paging limits nothing when the client may ask for a page of ten million rows.

## Example

Fails:

```yaml
parameters: [{name: size, in: query, schema: {type: integer}}]
```

Passes:

```yaml
parameters: [{name: size, in: query, schema: {type: integer, maximum: 100}}]
```

## How to fix it in Spring

```java
@GetMapping("/orders")
OrderPage list(@RequestParam(defaultValue = "20") @Max(100) int size) { ... }
```

`@Max` is enforced only when the request is validated, which needs `spring-boot-starter-validation`. A `Pageable` parameter is capped by `spring.data.web.pageable.max-page-size`, which springdoc does not write into the document; document the maximum on the parameter, or disable the rule.

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-SEC-021"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-021]
```

## Based on

- [OWASP API4:2023 Unrestricted Resource Consumption](https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/)

The wording and the implementation of this rule are original.
