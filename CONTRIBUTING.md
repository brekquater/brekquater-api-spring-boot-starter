# Contributing

Thank you for helping. This project is small on purpose, and contributions that keep it small are the most welcome: a well-tested rule, a false-positive fix, or clearer docs.

By taking part you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## Build

You need a JDK (17, 21 or 25). Maven comes from the wrapper.

```bash
./mvnw verify
```

That command is the main check. It must pass before you open a pull request.

To run the demo application:

```bash
./mvnw install -DskipTests
```

```bash
./mvnw -pl brekquater-api-demo spring-boot:run
```

Then open `http://localhost:8080/swagger-ui.html`, and `http://localhost:8080/brekquater/api/assessment` for the assessment. The demo starts with the `local` and `good` profiles; after `./mvnw verify` it also shows its own coverage and test results. To see an API that breaks the rules, with made-up coverage, test and vulnerability reports from `brekquater-api-demo/samples/bad`:

```bash
./mvnw -pl brekquater-api-demo spring-boot:run -Dspring-boot.run.profiles=local,bad
```

## Documentation site

The pages are Markdown files under `docs/`. The site around them is built with [Docusaurus](https://docusaurus.io/) from `website/`. To preview it, with Node.js 26 or later:

```bash
cd website
npm ci
npm start
```

Then open `http://localhost:3000/api/`. Search only works on a built site (`npm run build`, then `npm run serve`).

The `Docs` workflow builds the site on every pull request, so a broken link fails it.

A rule page is plain Markdown with front matter; the catalogue and the sidebar are built from it, and a test checks it against the rule's code:

```yaml
---
title: "BQ-API-001: Operation has an operationId"
description: "Every operation has a non-empty operationId."
slug: /rules/BQ-API-001
rule_id: BQ-API-001
severity: MINOR
category: DESIGN
reads: OPENAPI
---
```

Never change a rule page's `slug` or file name: every finding links to `https://starter.brekquater.com/api/rules/<RULE-ID>`, and released versions keep those links forever.

## Sign your commits (DCO)

This project uses the [Developer Certificate of Origin](https://developercertificate.org/) instead of a contributor licence agreement. Add a sign-off line to every commit:

```bash
git commit -s -m "Add rule for missing pagination"
```

CI rejects pull requests that contain commits without a `Signed-off-by:` line.

## Code rules

- Small functions (about 5 to 15 lines, at most 3 parameters) and small classes. Names that explain intent; no `Util`, `Helper` or `Manager` classes.
- Immutable data. No `null` in public APIs.
- Every source file starts with the SPDX header. A test checks this:

  ```java
  // SPDX-License-Identifier: Apache-2.0
  // Copyright Brekquater
  ```

- Comments explain why, never what. No commented-out code.
- Everything not meant for users is package-private.
- `brekquater-api-rules` never depends on Spring, and rules read the document only through `OpenApiContext`. Architecture tests enforce both.
- Tests describe behaviour in their names and use AssertJ.
- Ask in an issue before you change a public contract: a configuration property, the `Rule` interface, or the JSON schema.

## Add a rule in 5 steps

1. **Open a rule request** issue, so the check and its public source can be agreed first. A rule checks exactly one thing.
2. **Write the tests first**: a passing, a failing and an edge-case OpenAPI fixture, as inline YAML text blocks.
3. **Add one rule class** in `com.brekquater.api.rules.catalogue`, and add its name to `META-INF/services/com.brekquater.api.rules.Rule`. A rule that checks each operation on its own extends `OperationRule` and only implements `check`; see `OperationHasSummaryOrDescription`. A rule for only some operations extends `SelectedOperationRule`; see `GetHasNoRequestBody`. A rule with other targets (responses, paths, security entries) extends `DeclaredRule<T>`; see `ResponseContentHasSchema`.
4. **Add the doc page** `docs/rules/<RULE-ID>.md`, starting with the front matter shown under [Documentation site](#documentation-site): why it matters, bad and good YAML, the Spring fix, how to suppress it, and a "Based on" link.
5. **Run `./mvnw verify`**. The build fails if the rule is not registered, has no doc page, or touches the OpenAPI library directly instead of going through `OpenApiContext`.

Rule wording must be original. Cite the source of the idea; never copy text from another ruleset or guideline.

## Changelog and releases

If your change matters to users (a new rule, a fixed false positive, a changed default), add a line under
`## [Unreleased]` in [CHANGELOG.md](CHANGELOG.md), in the section that fits: Added, Changed, Fixed or Removed.
Internal changes such as refactoring or build updates need no entry.

Maintainers cut releases from `master`: they set the version, tag it, and publish to Maven Central. You never need
keys, tokens or access to any account to contribute. The `Release` workflow's dry run works on a fork too, if you
want to see the artifacts a release would contain.

Versions follow [Semantic Versioning](https://semver.org/). Until `1.0.0`, a minor version may change the public
contract (configuration properties, the `Rule` interface, the JSON schema), and the changelog always says so.

## Reporting security issues

Do not open a public issue. See [SECURITY.md](SECURITY.md).
