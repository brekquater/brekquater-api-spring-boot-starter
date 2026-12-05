---
title: "BQ-DES-004: DELETE has no request body"
description: "No DELETE operation declares a requestBody."
slug: /rules/BQ-DES-004
rule_id: BQ-DES-004
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** No `DELETE` operation declares a `requestBody`.

## Why it matters when you scale

HTTP gives a body on `DELETE` no defined meaning, and some servers, proxies and client libraries drop it or refuse the request. The call that worked in development then deletes nothing, or the wrong thing, behind a gateway.

## Example

Fails:

```yaml
paths:
  /orders:
    delete:
      requestBody: {content: {application/json: {}}}
      responses:
        '204': {description: No Content}
```

Passes:

```yaml
paths:
  /orders:
    delete:
      parameters: [{name: id, in: query, schema: {type: string}}]
      responses:
        '204': {description: No Content}
```

## How to fix it in Spring

Name what to delete in the path or in query parameters:

```java
@DeleteMapping("/orders")
@ResponseStatus(HttpStatus.NO_CONTENT)
void cancel(@RequestParam List<String> id) { ... }
```

For a large batch, use `POST` on an action resource such as `/orders/cancellations`.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DES-004"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-004]
```

## Based on

- [RFC 9110](https://www.rfc-editor.org/rfc/rfc9110#section-9.3.5), section 9.3.5 (DELETE).

The wording and the implementation of this rule are original.
