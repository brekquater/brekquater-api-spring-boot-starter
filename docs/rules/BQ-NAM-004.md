---
title: "BQ-NAM-004: Collection segment is plural"
description: "The path segment before an identifier is a plural. Listed, not scored."
slug: /rules/BQ-NAM-004
rule_id: BQ-NAM-004
severity: INFO
category: NAMING
reads: OPENAPI
---

**Checks:** The literal segment before each path parameter is plural: its last word (`orderItems` and `order-items` end in `items`) ends in `s`, or is one of `children`, `criteria`, `data`, `equipment`, `feedback`, `information`, `media`, `men`, `metadata`, `people`, `series`, `species` or `women`. Version segments such as `v1` and lookups such as `by-email` are not checked. This is a guess from spelling, so the finding is listed and does not change the score.

## Why it matters when you scale

`/orders` and `/orders/{id}` read as a list and one item of it. Mixing singular and plural names makes clients look up every path.

## Example

Fails:

```yaml
paths:
  /order/{id}: {}
```

Passes:

```yaml
paths:
  /orders/{id}: {}
```

## How to fix it in Spring

```java
@RequestMapping("/orders")
class OrdersController {}
```

Renaming a published path breaks clients, so add the new path and [deprecate](BQ-EVO-001.md) the old one.

## How to suppress it

A path cannot carry `x-brekquater-ignore`, so disable the rule for the whole application, or accept single findings in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-NAM-004]
```

## Based on

- Bogner, Kotstein and Pfaff, ["Do RESTful API Design Rules Have an Impact on the Understandability of Web APIs?"](https://arxiv.org/abs/2305.07346), Empirical Software Engineering 28, 2023 (rule PluralNoun)

The wording and the implementation of this rule are original.
