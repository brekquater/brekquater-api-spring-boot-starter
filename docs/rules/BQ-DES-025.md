---
title: "BQ-DES-025: Money is not a floating point number"
description: "Amounts of money are not float or double. Listed, not scored."
slug: /rules/BQ-DES-025
rule_id: BQ-DES-025
severity: INFO
category: DESIGN
reads: OPENAPI
---

**Checks:** No property whose name ends in the word `amount`, `price`, `balance`, `cost`, `fee`, `salary` or `total` is a number of format `float` or `double`. Money is recognised by name only, so the finding is listed and does not change the score.

## Why it matters when you scale

`0.1 + 0.2` is not `0.3` in binary floating point, and the difference shows up in invoices and reconciliations.

## Example

Fails:

```yaml
properties:
  totalPrice: {type: number, format: double}
```

Passes:

```yaml
properties:
  totalPrice: {type: number, format: decimal}
```

## How to fix it in Spring

```java
record Invoice(@Schema(format = "decimal") BigDecimal totalPrice) {}
```

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-DES-025"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-025]
```

## Based on

- [Zalando RESTful API Guidelines: money](https://opensource.zalando.com/restful-api-guidelines/#173)

The wording and the implementation of this rule are original.
