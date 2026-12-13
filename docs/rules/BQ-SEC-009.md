---
title: "BQ-SEC-009: API documents a rate limit"
description: "At least one operation documents 429 Too Many Requests. Listed, not scored."
slug: /rules/BQ-SEC-009
rule_id: BQ-SEC-009
severity: INFO
category: SECURITY
reads: OPENAPI
---

**Checks:** At least one operation documents a `429` response. A `4XX` range or `default` does not count, because neither says that requests are limited. The document is checked once. The finding is listed and does not change the score or the security rating.

## Why it matters when you scale

Without a limit, one client in a loop can take the capacity that all others share. Clients that know about `429` can wait and retry instead of failing.

## Example

Fails:

```yaml
paths:
  /orders:
    get:
      responses:
        '200': {description: OK}
```

Passes:

```yaml
paths:
  /orders:
    get:
      responses:
        '200': {description: OK}
        '429': {description: Too many requests}
```

## How to fix it in Spring

Limit the rate in your gateway or application first, then document the answer where it applies. Adding `429` without a limit behind it clears the finding and tells clients something false. With a limit on every path, this documents it:

```java
@Bean
OpenApiCustomizer documentsRateLimit() {
    return document -> document.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .forEach(operation -> operation.getResponses()
                    .computeIfAbsent("429", code -> new ApiResponse().description("Too many requests")));
}
```

The rule reads the document only; it cannot tell whether a limit is enforced.

## How to suppress it

The finding is about the whole document, so disable the rule for the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-009]
```

## Based on

- [OWASP API4:2023 Unrestricted Resource Consumption](https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/)
- [RFC 6585, section 4: 429 Too Many Requests](https://www.rfc-editor.org/rfc/rfc6585#section-4)

The wording and the implementation of this rule are original.
