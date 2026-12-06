---
title: "BQ-DES-018: Every operation follows the versioning"
description: "When some paths carry a version segment, the other business operations carry one too."
slug: /rules/BQ-DES-018
rule_id: BQ-DES-018
severity: INFO
category: DESIGN
reads: OPENAPI
---

**Checks:** When at least one path has a version segment such as `v1`, every other operation of the API has one too. Operations that are not part of the business API are left out: paths with an `actuator` or `error` segment, and paths ending in `version`, `health` or `info`. The rule is skipped when no path has a version segment. A version segment is a literal segment such as `v2`, `v1beta` or `2`; a template such as `{version}` is not read. INFO findings are shown but never counted in the score.

## Why it matters when you scale

Versioning only part of an API leaves clients unsure which operations can change under them, and a later `v2` cannot replace the operations that never had a `v1`. Spring lets an application version some handlers and not others, so nothing else catches it. This is INFO because some endpoints, such as a login or a webhook, are deliberately kept outside the version.

## Example

Fails:

```yaml
/v1/orders:
  get: {}
/customers:
  get: {}
```

Passes:

```yaml
/v1/orders:
  get: {}
/v1/customers:
  get: {}
```

## How to fix it in Spring

Put every controller under the same prefix. With Spring's path-segment versioning, the mapping carries the version segment:

```java
@RestController
@RequestMapping("/api/{version}/customers")
class CustomersController { ... }
```

and `spring.mvc.apiversion.use.path-segment=1` (the position of the segment) turns it on. See [API versioning](../versioning.md) for what each strategy shows in the document.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DES-018"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-018]
```

## Based on

- Zalando RESTful API Guidelines, rule [113](https://opensource.zalando.com/restful-api-guidelines/#113) (CC-BY 4.0): a consistent way of versioning across the API.
- Serbout and Pautasso, "How Are Web APIs Versioned in Practice? A Large-Scale Empirical Study", Journal of Web Engineering 23(4), 2024, [doi:10.13052/jwe1540-9589.2341](https://doi.org/10.13052/jwe1540-9589.2341).

The wording and the implementation of this rule are original.
