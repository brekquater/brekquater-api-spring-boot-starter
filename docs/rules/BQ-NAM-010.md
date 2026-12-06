---
title: "BQ-NAM-010: Enum values share one casing style"
description: "String enum values are written in one style."
slug: /rules/BQ-NAM-010
rule_id: BQ-NAM-010
severity: MINOR
category: NAMING
reads: OPENAPI
---

**Checks:** The string values of all enums are in one style: `UPPER_SNAKE_CASE`, `snake_case`, `camelCase`, `kebab-case` or `PascalCase`. The most common style decides, and a tie goes to the style first in that list (`UPPER_SNAKE_CASE` first, as Zalando asks). A value that is one word, such as `open`, `Open` or `RED`, fits every style and is not read, and neither is a value that is not an identifier.

## Why it matters when you scale

Clients write the values into code and into stored data. A mix of `IN_PROGRESS` and `inProgress` is a mistake a reader has to learn one value at a time.

## Example

Fails:

```yaml
Order:
  properties:
    status: {type: string, enum: [IN_PROGRESS, DONE_LATER]}
    kind: {type: string, enum: [fastLane, slowLane]}
Payment:
  properties:
    state: {type: string, enum: [NOT_PAID, PAID_LATE]}
```

Passes:

```yaml
Order:
  properties:
    status: {type: string, enum: [IN_PROGRESS, DONE_LATER]}
    kind: {type: string, enum: [FAST_LANE, SLOW_LANE]}
```

## How to fix it in Spring

Name the constants in one style, or set the text on each one:

```java
enum Kind {
    @JsonProperty("FAST_LANE") fastLane,
    @JsonProperty("SLOW_LANE") slowLane
}
```

## How to suppress it

This rule judges a schema, not one operation, so `x-brekquater-ignore` cannot cover it. To exempt it, disable the rule for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-NAM-010]
```

## Based on

- Zalando RESTful API Guidelines, rule [240](https://opensource.zalando.com/restful-api-guidelines/#240) (CC-BY 4.0): declare enum values using UPPER_SNAKE_CASE strings. This rule asks for one style, not that style.
- IBM OpenAPI Validator rule `ibm-enum-casing-convention` (Apache-2.0): related check, cited as prior art.

The wording and the implementation of this rule are original.
