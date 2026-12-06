---
title: "BQ-ERR-008: Response code is registered"
description: "Every response key is a registered HTTP status code, a range or default."
slug: /rules/BQ-ERR-008
rule_id: BQ-ERR-008
severity: MINOR
category: ERRORS
reads: OPENAPI
---

**Checks:** Every key under `responses` is `default`, a range such as `4XX`, or a status code in the [IANA HTTP Status Code Registry](https://www.iana.org/assignments/http-status-codes/http-status-codes.xhtml) (read on 2026-12-06). The codes `306` and `418`, which the registry lists as unused, are reported.

## Why it matters when you scale

A made-up code such as `299` or `499` means nothing to clients, proxies or generated code.

## Example

Fails:

```yaml
/orders:
  get:
    responses: {'299': {description: Mine}}
```

Passes:

```yaml
/orders:
  get:
    responses: {'200': {description: OK}}
```

## How to fix it in Spring

Use a registered code, or `@ResponseStatus` with an `HttpStatus` constant:

```java
@ApiResponse(responseCode = "422", description = "The order cannot be processed")
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-ERR-008"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-ERR-008]
```

## Based on

- IANA, [HTTP Status Code Registry](https://www.iana.org/assignments/http-status-codes/http-status-codes.xhtml).
- Zalando RESTful API Guidelines, rule [243](https://opensource.zalando.com/restful-api-guidelines/#243) (CC-BY 4.0): use official HTTP status codes.

The wording and the implementation of this rule are original.
