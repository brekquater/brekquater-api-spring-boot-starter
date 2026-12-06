---
title: "BQ-DES-020: No method tunnelling"
description: "No operation takes a header or parameter that overrides the HTTP method."
slug: /rules/BQ-DES-020
rule_id: BQ-DES-020
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** No operation declares the header `X-HTTP-Method-Override`, `X-HTTP-Method` or `X-Method-Override` (any case), or the query parameter `_method`.

## Why it matters when you scale

Tunnelling sends one method inside another, usually a PUT or DELETE inside a POST. Caches, proxies, logs and access rules then see the wrong method. Bogner et al. found that APIs which tunnel are harder to understand.

## Example

Fails:

```yaml
/orders/{id}:
  post:
    parameters: [{name: X-HTTP-Method-Override, in: header, schema: {type: string}}]
    responses: {'200': {description: OK}}
```

Passes:

```yaml
/orders/{id}:
  put:
    responses: {'200': {description: OK}}
```

## How to fix it in Spring

Map each operation to the method it is, and do not enable `HiddenHttpMethodFilter` for an API:

```java
@PutMapping("/orders/{id}")
Order replace(@PathVariable String id, @RequestBody NewOrder order) { ... }
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DES-020"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-020]
```

## Based on

- Bogner, Kotstein and Pfaff, ["Do RESTful API Design Rules Have an Impact on the Understandability of Web APIs?"](https://arxiv.org/abs/2305.07346), Empirical Software Engineering 28, 2023 (rule NoTunnel).
- Kotstein and Bogner (2021), *Which RESTful API Design Rules Are Important and How Do They Improve Software Quality? A Delphi Study with Industry Experts*, [arXiv 2108.00033](https://arxiv.org/abs/2108.00033): experts rated "do not tunnel" as highly important.

The wording and the implementation of this rule are original.
