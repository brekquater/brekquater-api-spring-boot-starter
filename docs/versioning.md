---
description: What springdoc writes into the OpenAPI document for each Spring API versioning strategy, which version rules the starter has, and which Spring settings make a version visible.
---

# API versioning

Spring Framework 7 can version an API itself (`spring.mvc.apiversion.*`, or `ApiVersionConfigurer`). The starter reads only the OpenAPI document, so what it can check depends on what springdoc writes there. Measured with springdoc 3.2.1 and Spring Boot 4.2:

| Strategy | What the document shows | Version rules can check it |
|---|---|---|
| Path segment, with `{version}` in the mapping and `version = "1"` on each handler (`use.path-segment`) | one path per version, with the number in place of the template: `/1/orders`, `/2/orders` | yes |
| Path segment, literal in the mapping (`/v1/orders`) | the path as written | yes |
| Path segment, version only in the configuration, not in the mapping | no version at all | no |
| Request header (`use.header`) or query parameter (`use.query-parameter`) | one operation, with a parameter whose `enum` lists the versions, for example `["2", "1"]`; `deprecated` is copied | partly: BQ-DES-015 sees the parameter, not the versions as separate operations |
| Media type (`use.media-type-parameter`) | no version | no |

The `Deprecation` and `Sunset` response headers that Spring can send for a version (`StandardApiVersionDeprecationHandler`) are never written into the document, and Spring does not expose the list of supported or deprecated versions to springdoc. A version that exists only in Spring's configuration cannot be checked from the document.

## Make the version visible

Put the version in the path, in the mapping, so each version is its own path in the document. For a header, query or media-type strategy, add the version to the document yourself (a parameter with an `enum`, or an `x-sunset` extension on the operation).

## The rules

| Rule | What it checks |
|---|---|
| [BQ-NAM-007](rules/BQ-NAM-007.md) | the version in a path is a major version only (`v2`, not `v2.1`) |
| [BQ-DES-015](rules/BQ-DES-015.md) | one versioning strategy across the API |
| [BQ-DES-016](rules/BQ-DES-016.md) | the version segment is at the same position in every path |
| [BQ-DES-017](rules/BQ-DES-017.md) | older versions are deprecated |
| [BQ-DES-018](rules/BQ-DES-018.md) | every business operation has a version segment, when some do |
| [BQ-DOC-011](rules/BQ-DOC-011.md) | `info.version` is semantic or a date |
| [BQ-DOC-012](rules/BQ-DOC-012.md), [BQ-DOC-013](rules/BQ-DOC-013.md) | a deprecated operation says what replaces it, and its sunset is a date |
| [BQ-DOC-014](rules/BQ-DOC-014.md) | `info.version` has the major version of the paths |
| [BQ-EVO-008](rules/BQ-EVO-008.md) | a breaking change raises the major version |
| [BQ-EVO-009](rules/BQ-EVO-009.md) | a sunset date did not move earlier |
| [BQ-EVO-010](rules/BQ-EVO-010.md) | the version did not go backwards |

## What the starter does not check

- Whether `v2` exists without `v1`: after `v1` is sunset, only `v2` may be left, so the document cannot tell a gap from a finished migration.
- How many versions are live, and whether a sunset date has passed: both depend on the date the check runs.
- Whether the `Deprecation` and `Sunset` headers are sent: they are not in the document.
