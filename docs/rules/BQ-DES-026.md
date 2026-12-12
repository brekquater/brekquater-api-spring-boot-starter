---
title: "BQ-DES-026: Creation accepts an Idempotency-Key"
description: "Some POST that creates a resource accepts an Idempotency-Key header. Listed, not scored."
slug: /rules/BQ-DES-026
rule_id: BQ-DES-026
severity: INFO
category: DESIGN
reads: OPENAPI
---

**Checks:** When the API has a `POST` that documents `201`, at least one such operation declares an `Idempotency-Key` request header. The document as a whole is checked, and the finding is listed only: the header is still an IETF draft.

## Why it matters when you scale

A client that times out cannot know whether its order was placed. Without a key it must choose between losing the order and placing it twice.

## Example

Fails:

```yaml
post:
  responses:
    '201': {description: Created}
```

Passes:

```yaml
post:
  parameters: [{name: Idempotency-Key, in: header, schema: {type: string}}]
  responses:
    '201': {description: Created}
```

## How to fix it in Spring

```java
@PostMapping("/orders")
Order place(
        @Parameter(description = "Makes a repeated request safe")
        @RequestHeader(name = "Idempotency-Key", required = false) @Size(max = 64) String key,
        @RequestBody NewOrder order) { ... }
```

The description and the `@Size` keep `BQ-DOC-005` and `BQ-SEC-008` satisfied. Declaring the header is not enough: the server has to remember the key and answer a repeat with the first result.

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-DES-026"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-026]
```

## Based on

- [IETF draft: The Idempotency-Key HTTP Header Field](https://datatracker.ietf.org/doc/draft-ietf-httpapi-idempotency-key-header/)

The wording and the implementation of this rule are original.
