---
title: "BQ-NAM-011: Schema names are identifiers"
description: "Names under components.schemas are plain identifiers."
slug: /rules/BQ-NAM-011
rule_id: BQ-NAM-011
severity: MINOR
category: NAMING
reads: OPENAPI
---

**Checks:** Every name under `components.schemas` is a plain identifier: letters, digits and `_`, not starting with a digit. A dot or a hyphen is reported.

## Why it matters when you scale

Code generators turn the schema name into a type name. A fully qualified Java class name such as `com.example.Order`, which springdoc writes when `springdoc.use-fqn` is on, becomes an odd or invalid name, and so does a hyphen.

## Example

Fails:

```yaml
components:
  schemas:
    com.example.Order: {type: object}
```

Passes:

```yaml
components:
  schemas:
    Order: {type: object}
```

## How to fix it in Spring

Turn off fully qualified names, or name the schema:

```java
@Schema(name = "Order")
record Order(String id) {}
```

## How to suppress it

This rule judges a schema, not one operation, so `x-brekquater-ignore` cannot cover it. To exempt it, disable the rule for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-NAM-011]
```

## Based on

- IBM OpenAPI Validator rule `ibm-schema-casing-convention` (Apache-2.0): related check, cited as prior art.
- OpenAPI Specification 3.1.0, [Components Object](https://spec.openapis.org/oas/v3.1.0#components-object): names may use letters, digits, `.`, `-` and `_`; this rule asks for the plain subset.

The wording and the implementation of this rule are original.
