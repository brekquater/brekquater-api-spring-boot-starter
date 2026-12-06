---
title: "BQ-DES-021: Numbers declare a format"
description: "Integer and number schemas declare a format such as int64 or decimal."
slug: /rules/BQ-DES-021
rule_id: BQ-DES-021
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** Every schema of type `integer` or `number` declares a `format`. A finding names one schema, parameter or operation and lists all its numbers that have none, so a class with ten `BigDecimal` fields is one finding. springdoc 3.2.1 writes `int32` for `Integer`, `int64` for `long` and `double` for `double`, but no format for `BigDecimal` and `BigInteger`. This is for an OpenAPI 3.1 document, springdoc's default; with `springdoc.api-docs.version=openapi_3_0` an `Integer` has no format either, and every `int` field is reported.

## Why it matters when you scale

Without a format a client cannot tell a 32-bit from a 64-bit integer, or a decimal from a double, and picks a type that loses digits. Money held in a `BigDecimal` is the usual victim.

## Example

Fails:

```yaml
Invoice:
  type: object
  properties:
    total: {type: number}
```

Passes:

```yaml
Invoice:
  type: object
  properties:
    total: {type: number, format: decimal}
```

## How to fix it in Spring

Set the format on the field, or once for the type with a customizer:

```java
record Invoice(@Schema(format = "decimal") BigDecimal total) {}
```

## How to suppress it

This rule judges a schema, not one operation, so `x-brekquater-ignore` cannot cover it. To exempt it, disable the rule for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-021]
```

## Based on

- Zalando RESTful API Guidelines, rule [171](https://opensource.zalando.com/restful-api-guidelines/#171) (CC-BY 4.0): define a format for number and integer types.
- IBM OpenAPI Validator rule `ibm-schema-type-format` (Apache-2.0): related check, cited as prior art.

The wording and the implementation of this rule are original.
