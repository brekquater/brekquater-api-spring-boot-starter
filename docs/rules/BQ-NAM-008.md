---
title: "BQ-NAM-008: Path has no format extension"
description: "No path segment ends in a format extension such as .json."
slug: /rules/BQ-NAM-008
rule_id: BQ-NAM-008
severity: MINOR
category: NAMING
reads: OPENAPI
---

**Checks:** No segment of a path ends in `.json`, `.xml`, `.csv`, `.yaml`, `.yml`, `.html`, `.txt` or `.pdf`, in any case. A segment such as `v1.2` is not an extension, and paths under `/.well-known/` are not read, because standards fix the names of files like `jwks.json` there.

## Why it matters when you scale

The format of a representation is chosen with the `Accept` header, so one resource keeps one URL. An extension in the path makes the same resource appear at several addresses. Spring no longer matches suffixes by itself, so an extension in a mapping is deliberate.

## Example

Fails:

```yaml
/orders.json:
  get: {}
```

Passes:

```yaml
/orders:
  get:
    responses:
      '200':
        description: OK
        content: {application/json: {}, text/csv: {}}
```

## How to fix it in Spring

Name the resource and select the format with `produces`:

```java
@GetMapping(path = "/orders", produces = "text/csv")
String exportCsv() { ... }
```

## How to suppress it

This rule reports paths, not operations, and `x-brekquater-ignore` only covers findings inside an operation. To exempt a path, disable the rule for the whole application.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-NAM-008]
```

## Based on

- RFC 9110, [section 12](https://www.rfc-editor.org/rfc/rfc9110#section-12): content negotiation.
- Kotstein and Bogner (2021), *Which RESTful API Design Rules Are Important and How Do They Improve Software Quality? A Delphi Study with Industry Experts*, [arXiv 2108.00033](https://arxiv.org/abs/2108.00033): experts rated "no file extensions in URIs" as moderately important.

The wording and the implementation of this rule are original.
