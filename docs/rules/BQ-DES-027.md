---
title: "BQ-DES-027: Response content is described"
description: "A success response holds no value that can be anything. Listed, not scored."
slug: /rules/BQ-DES-027
rule_id: BQ-DES-027
severity: INFO
category: DESIGN
reads: OPENAPI
---

**Checks:** Nothing inside a success response is free-form: no map with any value (`additionalProperties: {}`), no list of anything (`items: {}`) and no `$ref` to an empty schema. Error responses and requests are not checked. A property that is itself empty is reported by [BQ-DES-014](BQ-DES-014.md), and a free-form response as a whole by [BQ-API-005](BQ-API-005.md). The finding is listed and does not change the score.

## Why it matters when you scale

Clients cannot generate types for a value that can be anything, so each one guesses its shape, and a change breaks them without any change to the document. A `Map<String, Object>` that slipped in is also an easy way to send fields you did not mean to.

## Example

Fails:

```yaml
type: object
properties:
  data: {type: object, additionalProperties: {}}
```

Passes:

```yaml
type: object
properties:
  data: {type: object, additionalProperties: {type: string}}
```

## How to fix it in Spring

Replace `Object`, `JsonNode` or `Map<String, Object>` with a record, or with a map of one type:

```java
record Change(String collection, Map<String, String> data) {}
```

Sometimes any value is what you mean, as in a store that keeps each app's own records. Then describe it in the field's `@Schema(description = "...")` and leave the finding.

## How to suppress it

A finding inside a schema written in one operation is covered by `x-brekquater-ignore` with the value `["BQ-DES-027"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-027]
```

## Based on

- [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/), which ask for schemas that describe the data.

The wording and the implementation of this rule are original.
