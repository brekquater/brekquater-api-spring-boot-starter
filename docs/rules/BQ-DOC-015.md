---
title: "BQ-DOC-015: Deprecated operation documents the Deprecation header"
description: "A deprecated operation documents the Deprecation response header. Listed, not scored."
slug: /rules/BQ-DOC-015
rule_id: BQ-DOC-015
severity: INFO
category: DOCUMENTATION
reads: OPENAPI
---

**Checks:** Every deprecated operation declares a `Deprecation` header on a success response. The finding is listed and does not change the score.

## Why it matters when you scale

Clients do not reread documentation. A header reaches their logs while there is still time to move.

## Example

Fails:

```yaml
get:
  deprecated: true
  responses:
    '200': {description: OK}
```

Passes:

```yaml
get:
  deprecated: true
  responses:
    '200':
      description: OK
      headers: {Deprecation: {schema: {type: string}}}
```

## How to fix it in Spring

```java
@Deprecated
@GetMapping("/v1/orders")
@ApiResponse(responseCode = "200", headers = @Header(name = "Deprecation", schema = @Schema(type = "string")))
ResponseEntity<OrderPage> list() {
    return ResponseEntity.ok().header("Deprecation", "@1767225600").body(page());
}
```

The value is a date written as `@` and the seconds since 1970.

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-DOC-015"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DOC-015]
```

## Based on

- [RFC 9745: The Deprecation HTTP Response Header Field](https://www.rfc-editor.org/rfc/rfc9745.html)

The wording and the implementation of this rule are original.
