---
title: "BQ-SEC-008: Request string has maxLength"
description: "Strings a client sends declare their longest length. Listed, not scored."
slug: /rules/BQ-SEC-008
rule_id: BQ-SEC-008
severity: INFO
category: SECURITY
reads: OPENAPI
---

**Checks:** Every string a client can send declares `maxLength`, unless it has `enum`, `const` or `format`. A `pattern` alone does not count. Schemas of parameters and request bodies are checked, and every named schema they refer to; responses are not. A schema shared by requests and responses is checked, also for properties marked `readOnly`. The finding is listed and does not change the score or the security rating.

## Why it matters when you scale

An unlimited string reaches parsers, regular expressions, logs and database columns at whatever length the caller chooses.

## Example

Fails:

```yaml
type: object
properties:
  note: {type: string}
```

Passes:

```yaml
type: object
properties:
  note: {type: string, maxLength: 500}
```

## How to fix it in Spring

springdoc writes `maxLength` from `@Size`, and `@Valid` makes Spring enforce it:

```java
record NewOrder(
        @Size(max = 500) String note,
        @Size(max = 10) List<@Size(max = 50) String> tags) {}

@PostMapping("/orders")
void place(@Valid @RequestBody NewOrder order) {}
```

For the strings of a list, put `@Size` on the element type: on the field it limits only how many there are. springdoc does not write a limit for the values of a map from `Map<String, @Size(max = 50) String>`; use a list or a class with fields, or suppress the finding.

Validation needs `spring-boot-starter-validation`.

A field that is a string only in the document, such as a `LocalTime` you describe with `@Schema(type = "string")`, cannot take `@Size`: the validator refuses it. Its Java type already limits what is accepted, so document the length:

```java
record Arrival(@Schema(type = "string", pattern = "^([01]\\d|2[0-3]):[0-5]\\d$", maxLength = 5) LocalTime by) {}
```

## How to suppress it

A finding on a schema written in one operation is covered by `x-brekquater-ignore` with the value `["BQ-SEC-008"]` on that operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation). A finding on a shared schema, request body or parameter, or on a path parameter, is not; disable the rule for the whole application, or accept it in the [Maven plugin](../maven-plugin.md#accept-what-you-have-now):

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-008]
```

## Based on

- [OWASP API4:2023 Unrestricted Resource Consumption](https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/)

The wording and the implementation of this rule are original.
