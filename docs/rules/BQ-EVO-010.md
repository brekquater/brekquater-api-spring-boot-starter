---
title: "BQ-EVO-010: The version did not go backwards"
description: "info.version is not lower than the version of the baseline document."
slug: /rules/BQ-EVO-010
rule_id: BQ-EVO-010
severity: MINOR
category: DESIGN
reads: BASELINE
---

**Checks:** Compares `info.version` with the version of the baseline, the OpenAPI document of your last release (see [reports](../reports.md#breaking-changes-the-baseline-document)). Versions are read as numbers (`1.4.0`, `v2`, a missing minor or patch counting as 0) or as dates (`2026-11-27`), and compared number by number, so `1.10.0` is later than `1.9.0`. A pre-release label such as `-rc.1` is ignored. The rule is skipped when a version cannot be read, when one version is a date and the other is not, and when there is no baseline document.

## Why it matters when you scale

A version that goes backwards leaves tools that compare releases, and the people who read them, without a reliable order. It usually means the baseline came from another branch or the version was edited by hand.

## Example

Fails, with `1.4.0` as the baseline:

```yaml
info: {title: Orders API, version: 1.3.9}
```

Passes:

```yaml
info: {title: Orders API, version: 1.4.1}
```

## How to fix it in Spring

Raise the version, or take it from the build so it only moves forward:

```java
new OpenAPI().info(new Info().version(build.getVersion()));
```

If the baseline came from the wrong release, refresh it (see [reports](../reports.md#breaking-changes-the-baseline-document)).

## How to suppress it

Findings about the baseline cannot be suppressed per operation. Refresh the baseline once a change is released on purpose, or turn the rule off.

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-EVO-010]
```

## Based on

- [Semantic Versioning 2.0](https://semver.org/spec/v2.0.0.html), rule 11: versions have a precedence, which only makes sense if a new release is not lower than the last.

The wording and the implementation of this rule are original.
