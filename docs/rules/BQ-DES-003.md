---
title: "BQ-DES-003: Collection POST documents 201"
description: "A POST on a collection documents that it creates (201) or accepts (202)."
slug: /rules/BQ-DES-003
rule_id: BQ-DES-003
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** A `POST` on a collection documents `201`, `202` or `2XX`. A path is a collection when the API also has its items, as `/orders` with `/orders/{id}`. Other posts, such as `/login`, are not checked.

## Why it matters when you scale

`201` tells a client that something new exists, and `202` that it will. A plain `200` leaves it to guess, and tools that follow HTTP semantics cannot help.

## Example

Fails:

```yaml
paths:
  /orders:
    post:
      responses:
        '200': {description: OK}
  /orders/{id}:
    get:
      responses:
        '200': {description: OK}
```

Passes:

```yaml
paths:
  /orders:
    post:
      responses:
        '201': {description: Created}
  /orders/{id}:
    get:
      responses:
        '200': {description: OK}
```

## How to fix it in Spring

Say the status with `@ResponseStatus`:

```java
@PostMapping("/orders")
@ResponseStatus(HttpStatus.CREATED)
Order placeOrder(@RequestBody NewOrder order) { ... }
```

springdoc documents `ResponseEntity.created(...)` as `200`, because the status is only set when the method runs. Add `@ApiResponse(responseCode = "201", ...)` to such a method.

**On a released API this is a breaking change.** A client that tests for `200` stops working, and [BQ-EVO-006](BQ-EVO-006.md) reports the removed status as a major finding. Make the change with a new major version, or suppress this finding until then.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-DES-003"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-003]
```

## Based on

- [RFC 9110](https://www.rfc-editor.org/rfc/rfc9110#section-15.3.2), section 15.3.2 (201 Created).
- Bogner, Kotstein and Pfaff, ["Do RESTful API Design Rules Have an Impact on the Understandability of Web APIs?"](https://arxiv.org/abs/2305.07346), Empirical Software Engineering 28, 2023 (rule POSTCreate).
- Zalando RESTful API Guidelines, rule 220, [success codes](https://opensource.zalando.com/restful-api-guidelines/#220) (CC-BY 4.0).

The wording and the implementation of this rule are original.
