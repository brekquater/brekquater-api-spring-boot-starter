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

Put every controller under the same version prefix. With Spring's path-segment versioning, the mapping has a `{version}` segment and says which version it serves; springdoc writes one path per version, here `/api/1/customers`:

```java
@GetMapping(path = "/api/{version}/customers", version = "1")
List<Customer> list() { ... }
```

`spring.mvc.apiversion.use.path-segment=1` (the position of the segment) turns it on. A literal prefix such as `/api/v1/customers` works too. See [API versioning](../versioning.md) for what each strategy shows in the document.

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

- Spring Framework reference, [API Versioning](https://docs.spring.io/spring-framework/reference/web/webmvc-versioning.html): an application may version only some of its handlers.
- Serbout and Pautasso, "How Are Web APIs Versioned in Practice? A Large-Scale Empirical Study", Journal of Web Engineering 23(4), 2024, [doi:10.13052/jwe1540-9589.2341](https://doi.org/10.13052/jwe1540-9589.2341).

The wording and the implementation of this rule are original.
