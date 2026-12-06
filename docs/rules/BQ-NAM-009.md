---
title: "BQ-NAM-009: Path parameters are separated"
description: "Path parameters have a resource name between them."
slug: /rules/BQ-NAM-009
rule_id: BQ-NAM-009
severity: MINOR
category: NAMING
reads: OPENAPI
---

**Checks:** A path has no two path parameters next to each other (`/orders/{year}/{month}`) and no segment with two of them (`/orders/{a}-{b}`). A segment that mixes one parameter with text, such as `{id}.json`, is not read by this rule.

## Why it matters when you scale

Two values in a row do not say what each one identifies, and the first often means "a collection of" the second. A resource name between them reads as a hierarchy.

## Example

Fails:

```yaml
/orders/{orderId}/{itemId}:
  get: {}
```

Passes:

```yaml
/orders/{orderId}/items/{itemId}:
  get: {}
```

## How to fix it in Spring

Add the collection name to the mapping:

```java
@GetMapping("/orders/{orderId}/items/{itemId}")
Item find(@PathVariable String orderId, @PathVariable String itemId) { ... }
```

## How to suppress it

This rule reports paths, not operations, and `x-brekquater-ignore` only covers findings inside an operation. To exempt a path, disable the rule for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-NAM-009]
```

## Based on

- IBM OpenAPI Validator rule `ibm-no-consecutive-path-parameter-segments` (Apache-2.0): the same check, cited as prior art.
- Kotstein and Bogner (2021), *Which RESTful API Design Rules Are Important and How Do They Improve Software Quality? A Delphi Study with Industry Experts*, [arXiv 2108.00033](https://arxiv.org/abs/2108.00033): experts rated "consecutive path parameters" as a high-importance violation.

The wording and the implementation of this rule are original.
