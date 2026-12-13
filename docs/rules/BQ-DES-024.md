---
title: "BQ-DES-024: 201 response has a Location header"
description: "A POST that answers 201 says where the new resource is."
slug: /rules/BQ-DES-024
rule_id: BQ-DES-024
severity: MINOR
category: DESIGN
reads: OPENAPI
---

**Checks:** Every `POST` that documents `201` declares a `Location` header on that response.

## Why it matters when you scale

Without the address, each client builds it from the body and the path, and every one of them breaks when the path changes.

## Example

Fails:

```yaml
post:
  responses:
    '201': {description: Created}
```

Passes:

```yaml
post:
  responses:
    '201':
      description: Created
      headers: {Location: {schema: {type: string}}}
```

## How to fix it in Spring

```java
@PostMapping("/orders")
@ResponseStatus(HttpStatus.CREATED)
@ApiResponse(responseCode = "201", headers = @Header(name = "Location", schema = @Schema(type = "string")))
ResponseEntity<Order> place(@RequestBody NewOrder order) {
    Order placed = orders.place(order);
    return ResponseEntity.created(URI.create("/orders/" + placed.id())).body(placed);
}
```

If nothing with an address was created, such as a token, a one-time code or the result of a calculation, the fix is not a `Location` header: answer `200`.

## How to suppress it

A finding on an operation is covered by `x-brekquater-ignore` with the value `["BQ-DES-024"]` on it (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema or on the whole API is not; disable the rule, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now) or on the [command line](../cli.md):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-DES-024]
```

## Based on

- [RFC 9110, section 15.3.2: 201 Created](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.3.2)

The wording and the implementation of this rule are original.
