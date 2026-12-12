---
title: "BQ-SEC-023: Creation body does not set server-owned fields"
description: "The body that creates a resource does not let the client set its identifier or audit fields."
slug: /rules/BQ-SEC-023
rule_id: BQ-SEC-023
severity: MINOR
category: SECURITY
reads: OPENAPI
---

**Checks:** The body of a `POST` that documents `201` has no writable property named `id`, `createdAt`, `updatedAt`, `createdBy` or `updatedBy` (with or without `_`). Properties marked `readOnly` pass. Only the body's own properties and those of its `allOf`, `anyOf` and `oneOf` branches are checked, not nested objects.

## Why it matters when you scale

A handler that copies the body onto an entity lets a client choose an identifier that belongs to someone else, or rewrite when something happened.

## Example

Fails:

```yaml
requestBody:
  content:
    application/json:
      schema:
        properties: {id: {type: string}, total: {type: integer}}
```

Passes:

```yaml
requestBody:
  content:
    application/json:
      schema:
        properties: {id: {type: string, readOnly: true}, total: {type: integer}}
```

## How to fix it in Spring

```java
record Order(@Schema(accessMode = Schema.AccessMode.READ_ONLY) String id, int total) {}
```

`readOnly` documents the intent; it does not stop Jackson reading the field. A request type without the field does both.

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-SEC-023"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-023]
```

## Based on

- [OWASP API3:2023 Broken Object Property Level Authorization](https://owasp.org/API-Security/editions/2023/en/0xa3-broken-object-property-level-authorization/)

The wording and the implementation of this rule are original.
