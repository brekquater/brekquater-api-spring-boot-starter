---
title: "BQ-DOC-014: Description version matches the path version"
description: "When every path is under the same major version, info.version has that major version."
slug: /rules/BQ-DOC-014
rule_id: BQ-DOC-014
severity: INFO
category: DOCUMENTATION
reads: OPENAPI
---

**Checks:** When every versioned path names the same major version (all `v1`), the major number of `info.version` is that version. `info.version` is read as a number such as `1.4.0` or `v1`. The rule is skipped when the paths name several major versions, when no path has a version segment, when `info.version` is a date such as `2026-11-27`, or when it cannot be read. INFO findings are shown but never counted in the score.

## Why it matters when you scale

The path says "version 1" and the description says "version 3.4.0": a client reading both cannot tell which one names the API. Most teams that put a release number in `info.version` do so on purpose, which is why this is INFO.

## Example

Fails:

```yaml
info: {title: Orders API, version: 3.4.0}
paths:
  /v1/orders:
    get: {}
```

Passes:

```yaml
info: {title: Orders API, version: 1.4.0}
paths:
  /v1/orders:
    get: {}
```

## How to fix it in Spring

Describe the API with the version of its paths, and keep the application's release number elsewhere:

```java
@Bean
OpenAPI api() {
    return new OpenAPI().info(new Info().title("Orders API").version("1.4.0"));
}
```

## How to suppress it

This rule judges the document's version, not one operation, so it can only be turned off for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DOC-014]
```

## Based on

- Zalando RESTful API Guidelines, rule [116](https://opensource.zalando.com/restful-api-guidelines/#116) (CC-BY 4.0): use semantic versioning for `info.version`, whose major number this rule compares with the paths.
- [Semantic Versioning 2.0](https://semver.org/spec/v2.0.0.html), rule 8.

The wording and the implementation of this rule are original.
