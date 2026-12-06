---
title: "BQ-DES-022: Inline enums are shared"
description: "An enum that appears in several places is one named schema."
slug: /rules/BQ-DES-022
rule_id: BQ-DES-022
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** The same enum, two or more values in any order, is not written inline at two or more places. A named enum under `components.schemas` that is used through `$ref` is the fix, and enums with one value are not read. Each place is a finding.

## Why it matters when you scale

springdoc writes an enum in place wherever a field uses it. Generators then produce one type for each copy, and a client cannot pass a value of one to a method that takes another.

## Example

Fails:

```yaml
Order:
  properties:
    status: {type: string, enum: [OPEN, CLOSED]}
Invoice:
  properties:
    state: {type: string, enum: [OPEN, CLOSED]}
```

Passes:

```yaml
Status: {type: string, enum: [OPEN, CLOSED]}
Order:
  properties:
    status: {$ref: '#/components/schemas/Status'}
```

## How to fix it in Spring

Ask springdoc for a named schema:

```java
@Schema(enumAsRef = true)
enum Status { OPEN, CLOSED }
```

Or set `ModelResolver.enumsAsRef` to `true` to do it for every enum.

## How to suppress it

This rule judges a schema, not one operation, so `x-brekquater-ignore` cannot cover it. To exempt it, disable the rule for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-022]
```

## Based on

- springdoc-openapi FAQ: enums are inlined unless `enumAsRef` is set.
- IBM OpenAPI Validator rule `ibm-avoid-inline-schemas` (Apache-2.0): related check, cited as prior art.

The wording and the implementation of this rule are original.
