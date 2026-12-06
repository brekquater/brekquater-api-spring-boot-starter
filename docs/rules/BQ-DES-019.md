---
title: "BQ-DES-019: Success status fits the method"
description: "A GET, HEAD or OPTIONS does not document 201; a PUT and a DELETE document only the success codes that suit them."
slug: /rules/BQ-DES-019
rule_id: BQ-DES-019
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** Each exact `2xx` response of an operation fits its method: `GET`, `HEAD` and `OPTIONS` do not document `201`; `PUT` documents only `200`, `201`, `202` or `204`; `DELETE` only `200`, `202` or `204`. `POST` and `PATCH` are not restricted, and ranges such as `2XX` are not read.

## Why it matters when you scale

A GET creates nothing, so a `201` on it means the handler or the document is wrong, and clients and caches act on the status. The usual cause in Spring is `@ResponseStatus(HttpStatus.CREATED)` on the class, which applies to every handler in it.

## Example

Fails:

```yaml
/orders/{id}:
  get:
    responses: {'201': {description: Created}}
```

Passes:

```yaml
/orders/{id}:
  get:
    responses: {'200': {description: OK}}
```

## How to fix it in Spring

Put `@ResponseStatus` on the handler that creates, not on the class:

```java
@ResponseStatus(HttpStatus.CREATED)
@PostMapping
Order create(@RequestBody NewOrder order) { ... }
```

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DES-019"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-019]
```

## Based on

- RFC 9110, [section 9.3.4](https://www.rfc-editor.org/rfc/rfc9110#section-9.3.4) (PUT) and [section 9.3.5](https://www.rfc-editor.org/rfc/rfc9110#section-9.3.5) (DELETE): the statuses these methods answer with.
- Zalando RESTful API Guidelines, rule [148](https://opensource.zalando.com/restful-api-guidelines/#148) (CC-BY 4.0): use HTTP methods correctly.

The wording and the implementation of this rule are original.
