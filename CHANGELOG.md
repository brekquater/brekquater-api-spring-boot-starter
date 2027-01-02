# Changelog

All notable changes to this project are recorded here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Upgrading from 0.4.0

- If you run your application with the `dev` profile to see the panel, use `local` instead, also in `@ActiveProfiles` of a test that reads the assessment. To keep the panel in `dev`, set `brekquater.api.panel.mode: public` in `application-dev.yml`, only if that environment is not deployed.

### Added

- The GitHub Action shows the score and the findings on the workflow run's page, and writes them to a file, its new output `result-file`.
- A second action, `brekquater/brekquater-api-spring-boot-starter/comment`, shows that result in one comment on the pull request and updates it on every push. It is optional. See [Comment on the pull request](docs/cli.md#comment-on-the-pull-request).

### Changed

- **The panel and the assessment are shown by default only in the `local` profile, no longer in `dev`.** Many teams deploy an environment called `dev`, which then showed every finding to anyone who could reach it, without a warning. The warning about an exposed Swagger UI or assessment now covers `dev` too.
- When the assessment is off because the `local` profile is not active, the application says so once at startup, instead of only answering 404.
- The command line, the Maven plugin and the GitHub Action pass an OpenAPI document with no operations, with a warning, instead of failing it as incomplete, so a new project passes before its first endpoint. `--accept` and the `accept` goal still write nothing for such a document.

## [0.4.0] - 2026-12-19

Fixes from building a real service with the starter: the API can be checked without its database, the report rules stop failing on stale reports, and several fix texts now lead to the right change. The GitHub Action downloads the released command line and works on Linux, Windows and macOS.

- Built against Spring Boot 4.2.0 and springdoc-openapi 3.3.0. Spring Boot 4.1 applications and springdoc-openapi 3.2.1 still work.

### Upgrading from 0.3.0

- A test that expects no findings at all can now fail on `BQ-DES-027`, which is listed and never scored. Fix the value, or leave `INFO` findings out of the assertion, as the Brekquater templates do.
- The starter now brings springdoc-openapi 3.3.0, which documents a Kotlin property with a default value as optional in requests. A schema used by requests and responses then gets a second copy with the `Request` suffix, so generated clients see new type names. See [springdoc's release notes](https://github.com/springdoc/springdoc-openapi/releases/tag/v3.3.0).

### Added

- `BQ-DES-027`, listed only: a success response holds no free-form value, such as a `Map<String, Object>`, a `List<Object>` or a `JsonNode` field.
- `@AutoConfigureBrekquaterApi` adds the assessment to a `@WebMvcTest`, so the API can be checked without starting the database and other services behind it.

### Changed

- The GitHub Action downloads the released command line from Maven Central and checks its checksum, instead of building it, when its own version is released.

### Fixed

- The GitHub Action no longer fails on a Windows runner when it has to build the command line, as it does for a commit that is not a release: the Maven wrapper rejected its own download there.
- `x-brekquater-ignore` on a `POST` now works for `BQ-DES-026`, whose finding is about the whole API. The `BQ-SEC-009` page no longer suggests adding `429` without a limit, and the `BQ-DES-014` page covers `type` in a schema built in Java.
- The fix of `BQ-DES-007` covers a `304` beside a `200`, and the `BQ-DES-014` page no longer advises `@Schema(type = "object")`, which documents a string in OpenAPI 3.1.
- The fix of `BQ-SEC-008` says to use `@Schema(maxLength = ...)` for a value that is a string only in the document, such as a `LocalTime`, which `@Size` cannot limit.
- The fix of `BQ-DES-024` says to answer `200` when nothing with an address was created, and the fix of `BQ-ERR-001` says that a `default` response also drops the success response. The `BQ-SEC-001` page shows how to keep public endpoints in one list for Spring Security and the document.
- The rules that read build reports (`BQ-ARC-001`, `BQ-ARC-002`, `BQ-TST-001` to `BQ-TST-003`) say to run a clean build, as a report from an earlier run stays on disk otherwise. The [build reports](docs/reports.md) page shows how to run a quality test after the other tests.
- A category whose rules found nothing to check, such as Security on an API with no operations, is no longer shown as assessed. The JSON report gives it `assessed: false` with the new reason `NOTHING_TO_CHECK`, and it no longer counts in `assessedCategories`.
- A test that asserts there are no findings no longer keeps failing on its own report: `BQ-TST-003` leaves out a test whose failure names a rule. For rule authors, `FailedTest` gains `quotesFindings`; its earlier constructors remain, but record patterns on it must change.

## [0.3.0] - 2026-12-12

The catalogue grows from 87 to 112 rules, and the rules now run outside Maven too: a command line jar and a GitHub Action check an OpenAPI file in any build. Findings are printed once per rule with the fix, and each place names the controller method to change.

- Built against Spring Boot 4.2.0 and springdoc-openapi 3.2.1, as `0.2.0` was. Spring Boot 4.1 applications are still supported.

### Upgrading from 0.2.0

- New rules can report an API that passed before. A build with `failOn` set to `MINOR`, or a test that expects no findings at all, as in the Brekquater templates, will fail until you fix, accept or disable them. Run the check once and read the list before you upgrade CI.
- `BQ-API-007` reports an operation that documents no success response. If `@ApiResponse` sits on a controller class, springdoc documents no `200` for its methods without `@ResponseStatus`: add `@ResponseStatus(HttpStatus.OK)` to them.

### Added

- The command line and the Maven plugin name the `query` operations and `additionalOperations` of OpenAPI 3.2, which no rule checks, and a quality gate does not pass over them.
- The repository is a GitHub Action that checks an OpenAPI file with the command line.
- Seven rules. A page size declares a maximum (`BQ-SEC-021`), request numbers declare both bounds (`BQ-SEC-022`, listed only), a body that creates a resource does not let the client set `id` or audit fields (`BQ-SEC-023`), a `201` documents `Location` (`BQ-DES-024`), and three more are listed only: money is not a floating point number (`BQ-DES-025`), a creation accepts an `Idempotency-Key` (`BQ-DES-026`) and a deprecated operation documents the `Deprecation` header (`BQ-DOC-015`).
- The command line can leave rules out (`--disable`), accept the findings there are (`--accept`, in the same `brekquater-accepted.json` the Maven plugin uses) and print only new ones (`--new-only`), with a count of the accepted entries that no longer match.
- `AcceptedFindings`, `FindingKey` and `FindingKeys` are public in `brekquater-api-rules`, shared by the Maven plugin and the command line.
- `brekquater-api-cli`: `java -jar brekquater-api-cli-<version>-all.jar openapi.yaml --fail-on MAJOR` checks an OpenAPI file from the command line and prints each rule's fix once with the places that need it. The exit status says whether the check passed. For Gradle builds, commit hooks and coding agents; see [Command line](https://starter.brekquater.com/api/cli).
- 2 architecture rules over the Surefire and Failsafe reports, the first of the `ARCHITECTURE` category: no ArchUnit or Spring Modulith rule is broken (`BQ-ARC-001`, major) and the project has an architecture test (`BQ-ARC-002`, listed only). A passing architecture test is recognised by the name of its class, such as `ArchitectureTest` or `ModularityTests`. Scores can change.
- For rule authors: `FailedTest.architectureViolation()` and `brokenRule()`, and `TestResults.architectureTests()`. The old constructors remain; record patterns on the two records must change.
- 3 versioning rules: every operation follows the versioning when some paths have a version segment (`BQ-DES-018`, listed only), `info.version` has the major version of the paths (`BQ-DOC-014`, listed only), and the version did not go backwards since the baseline (`BQ-EVO-010`, minor). A new page, [API versioning](https://starter.brekquater.com/api/versioning), shows what each Spring strategy writes into the document. Scores can change.

- 8 HTTP semantics rules: path parameters match the path template (`BQ-API-006`), an operation documents a success response (`BQ-API-007`), the success status fits the method (`BQ-DES-019`), no method tunnelling (`BQ-DES-020`), no format extension in a path (`BQ-NAM-008`), no path parameters next to each other (`BQ-NAM-009`), a `429` says when to retry (`BQ-ERR-007`) and every response code is registered (`BQ-ERR-008`), all minor. Scores can change.
- For rule authors: `ApiResponse.headers()`, the names of the headers a response declares in lower case. The old constructor remains; record patterns on `ApiResponse` must change.

- 5 schema rules, all minor: numbers declare a format (`BQ-DES-021`), the same inline enum is made a named schema (`BQ-DES-022`), a JSON success response is an object (`BQ-DES-023`), enum values share one casing style (`BQ-NAM-010`) and schema names are plain identifiers (`BQ-NAM-011`). Scores can change.

### Changed

- A place inside a parameter names the parameter, as in `GET /orders (listOrders) at parameter size`, instead of its position (`at parameters/0/schema`), in the build output, the command line and the strict mode failure.
- `BQ-SEC-022` leaves out path parameters, which name a resource rather than an amount.
- `BQ-DES-026`'s fix gives the header a description and a length, so following it no longer adds `BQ-DOC-005` and `BQ-SEC-008` findings.
- The command line prints its options for `--help` and `-h` and its version for `--version`, says when a file it was given is a directory, and counts the accepted entries of rules it does not run.
- The dashboard also opens at `/brekquater/api/`, with a slash at the end.
- In the strict mode failure, a place names the controller class and method that serve the operation, read from Spring MVC's handler mappings: `GET /orders (OrdersController#listOrders)`
- A place in the build output and in the strict mode failure names its `operationId`, which springdoc takes from the controller method: `GET /orders (listOrders)`. `OperationNames` in `brekquater-api-rules` is the public lookup
- The strict mode startup failure lists blockers the same way, with the fix and the rule's page, instead of a line for each place without a fix. `FindingGroups` in `brekquater-api-rules` is the shared, public writer of these lines
- The `check` goal prints findings once for each rule with the fix and the rule's page, then one line for each place (`GET /orders` instead of a JSON Pointer), and its failure message names the failing rules with their counts. An AI agent asked to fix the findings can act on the build output alone, in a fraction of the tokens
- `BQ-TST-003` no longer reports a broken architecture rule; `BQ-ARC-001` does. A finding you accepted under `BQ-TST-003` for one shows as new.

## [0.2.0] - 2026-12-06

The catalogue grows from 25 to 87 rules, the starter reads static analysis reports and a baseline of your last release, and a Maven plugin runs the same rules in your build.

### Upgrading from 0.1.0

- You need springdoc-openapi 3.2.1 or later. If your build pins an older springdoc version, raise it or remove the pin.
- With strict mode on, startup can now fail where it passed before: the new rule `BQ-SEC-010` (no OAuth password flow) is a blocker.
- If you wrote your own code against the rules API: `ApiOperation` and `OpenApiContext` have new methods, which any implementation of yours must add. The records `ApiSecurityRequirement` (`schemeNames` became `scopes`) and `BuildReports` (new `baseline` and `staticAnalysis`) changed their components; their old constructors and `schemeNames()` remain, but record patterns on them must change. A `switch` over `RuleInput` must handle `BASELINE` and `STATIC_ANALYSIS`.
- Your application's Spring Boot version still decides which Jackson it runs. Spring Boot 4.1.0 to 4.1.2 manage versions affected by CVE-2026-110879; with `spring-boot-starter-parent`, set the property `jackson-bom.version` to 3.1.8 or later, or move to Spring Boot 4.2.0.

### Added

- 3 code quality rules over the SARIF reports of static analysis tools such as PMD, SpotBugs and Checkstyle: no result of level error (`BQ-QUA-001`, major), warning (`BQ-QUA-002`, minor) or note (`BQ-QUA-003`, listed only). They are the first rules of the `CODE_QUALITY` category, so a project that already writes such reports to the default places will see its score change. Set other places with `brekquater.api.reports.static-analysis`. The Maven plugin reads the same files (`staticAnalysisReports`), accepts such findings without their line number and leaves them out of its own SARIF file. See [build reports](docs/reports.md#static-analysis-sarif).
- 3 security rules over the same SARIF reports: results whose rule is tagged `security` or has a `security-severity` score, such as those of Find Security Bugs, PMD's security ruleset, Semgrep or Trivy. A score of 7.0 or more, or an error or warning without a score, is major (`BQ-SEC-018`); 4.0 to below 7.0 is minor (`BQ-SEC-019`); the rest is listed only (`BQ-SEC-020`). The `BQ-QUA` rules no longer count these results. For rule authors: `AnalysisIssue.security()` and `securityScore()`.
- 6 error and design rules: a secured operation documents `401` (`BQ-ERR-003`), an operation with input `400` or `422` (`BQ-ERR-004`), one with a path parameter `404` (`BQ-ERR-005`, listed only), success bodies carry no error fields (`BQ-ERR-006`, listed only), a `POST` on a collection documents `201` or `202` (`BQ-DES-003`) and a `DELETE` takes no body (`BQ-DES-004`). Scores can change.
- Four documentation and naming rules: `BQ-DOC-005` (parameter descriptions), `BQ-DOC-006` (no generated tag names), `BQ-DOC-007` (examples in JSON bodies, problem details aside) and `BQ-NAM-004` (plural collection names).
- Three resource limit rules, all listed only: lists and strings in requests declare `maxItems` (`BQ-SEC-007`) and `maxLength` (`BQ-SEC-008`), and the API documents `429` (`BQ-SEC-009`).
- For rule authors: `ApiSchemaShape.maxItems()` and `maxLength()`.
- For rule authors: `ApiParameter.description()`, `ApiOperation.tags()` (your own implementations of `ApiOperation` must add it), `ApiMediaType.hasExample()` and `bodyProperties()`.
- `BQ-ERR-006` now also checks responses shared through `components/responses`.
- A new input, `STATIC_ANALYSIS`, in the assessment's `inputs` list, and `AssessmentContext.staticAnalysis()` for rules.
- `brekquater-api-maven-plugin`: its `check` goal runs the rules on an OpenAPI file during the build, without starting the application. It writes the same JSON report as the starter and fails the build only for the severities `failOn` names (none by default). Its `accept` goal records the current findings in `brekquater-accepted.json`, so only new ones fail the build. It also writes SARIF 2.1.0 for GitHub code scanning. See [the Maven plugin](docs/maven-plugin.md).
- 9 rules, checked against what springdoc generates for real controllers:
  - design: a `200` has a body, otherwise `204` (`BQ-DES-005`); no two paths differ only in variable names (`BQ-DES-006`); `204`, `205` and `304` have no body (`BQ-DES-007`); `PATCH` uses JSON Merge Patch or JSON Patch (`BQ-DES-008`); schema patterns are anchored with `^` and `$` (`BQ-DES-009`);
  - documentation: no `*/*` media types (`BQ-DOC-008`);
  - naming: property names share one case style (`BQ-NAM-005`);
  - security: no OAuth password flow (`BQ-SEC-010`, a blocker, from RFC 9700) and no sensitive Actuator endpoint in the document (`BQ-SEC-011`).
- Rules can read request body media types, every schema with its location, and OAuth flows (`ApiOperation.requestContent()`, `OpenApiContext.schemas()`, `OpenApiContext.oauthFlows()`).
- 10 security rules, checked against what springdoc generates for real `@SecurityScheme` and `@SecurityRequirement` annotations:
  - authentication: HTTP Basic is not the only login (`BQ-SEC-003`); no API key in the query string (`BQ-SEC-004`); no credentials in path or query parameters (`BQ-SEC-005`); no Negotiate or OAuth 1.0 scheme (`BQ-SEC-015`); HTTP schemes are IANA-registered, which catches `scheme: JWT` (`BQ-SEC-016`);
  - OAuth: no implicit flow (`BQ-SEC-012`, from RFC 9700); required scopes are declared (`BQ-SEC-013`); flow URLs use https (`BQ-SEC-014`);
  - transport and data: declared servers use https (`BQ-SEC-006`); no password or secret is returned unless write-only (`BQ-SEC-017`).
- Rules can read security schemes, the scopes of each security requirement, the scopes and URLs of OAuth flows, the `servers` list, and whether a schema refers to another one or is write-only (`OpenApiContext.securitySchemes()`, `servers()`, `ApiSecurityRequirement.scopes()`, `ApiOAuthFlow.scopes()`, `ApiSchemaNode.writeOnly()`).
- 8 schema rules, checked against what springdoc generates for real annotations:
  - design: a format fits its type (`BQ-DES-010`); enum values match the type (`BQ-DES-011`) and are unique (`BQ-DES-012`); a discriminator's property is defined and required (`BQ-DES-013`); every property is typed (`BQ-DES-014`);
  - naming: no two properties of an object differ only in case (`BQ-NAM-006`);
  - documentation: examples and defaults of schemas (`BQ-DOC-009`), and examples of parameters and JSON bodies (`BQ-DOC-010`), are valid against their schema.
- A new dependency, the [networknt JSON Schema validator](https://github.com/networknt/json-schema-validator) 3.0.9 (Apache-2.0), validates those examples. It brings `com.ethlo.time:itu` and SLF4J; its YAML reader is excluded. It never fetches a `$ref`.
- 9 breaking-change rules (`BQ-EVO-001` to `BQ-EVO-009`), which compare the OpenAPI document with the one of your last release, committed as `openapi-baseline.json` (JSON or YAML; set another path with `brekquater.api.reports.baseline`):
  - no operation removed without being deprecated first (`BQ-EVO-001`); no parameter (`BQ-EVO-002`), request body or request property (`BQ-EVO-003`) became required; no required response property removed (`BQ-EVO-004`); no request enum value removed (`BQ-EVO-005`); no success status removed (`BQ-EVO-006`); no incompatible type change (`BQ-EVO-007`);
  - a breaking change raises the major version (`BQ-EVO-008`); an `x-sunset` does not move earlier (`BQ-EVO-009`).
- A new input, `BASELINE`, in the assessment's `inputs` list, and the panel lists the baseline's age with the other reports.
- Rules can read the changes since the baseline (`AssessmentContext.changes()`, `ApiChanges`, `ApiChange`).
- `UnreadableReportException(String)` is public, so report readers outside the rules module can say why a file was not used.
- The rules module can read files itself, without Spring: `ApiDocument` reads an OpenAPI document, and `ReportLocations` and `BuildReportFiles` find and read the build reports and the baseline. It now depends on `swagger-core` and `jackson-dataformat-yaml` at runtime.
- 7 versioning rules, checked against what springdoc 3 generates for Spring's own API versioning and for hand-written version prefixes:
  - `info.version` is `MAJOR.MINOR.PATCH` or a date (`BQ-DOC-011`);
  - the API uses one versioning mechanism, a path segment, a header or a query parameter (`BQ-DES-015`); path versions name the major version only (`BQ-NAM-007`) and sit at the same position (`BQ-DES-016`); when several majors coexist, the older ones are deprecated (`BQ-DES-017`, INFO);
  - a deprecated operation says what replaces it (`BQ-DOC-012`), and an `x-sunset` is a date (`BQ-DOC-013`).
- Rules can read whether an operation is deprecated and its `x-sunset` (`ApiOperation.deprecated()`, `ApiOperation.sunset()`).
- Rules can read what each schema accepts and its already validated examples (`ApiSchemaNode.shape()`, `OpenApiContext.examples()`).
- `{base-path}/openapi` serves the assessed OpenAPI document to the dashboard, under the same mode and access check as the assessment.

### Changed

- Built against Spring Boot 4.2.0. Spring Boot 4.1 applications are still supported.
- The schema validator no longer logs `Unknown keyword components` when it checks examples.
- Built against springdoc-openapi 3.2.1, which brings swagger-core 3.0.0 on Jackson 3. Applications need springdoc-openapi 3.2.1 or later, and the starter no longer uses Jackson 2.
- The panel inside Swagger UI is now a column on the right of the operations on screens at least 1200 pixels wide; narrower screens keep the collapsible bar under the title. It is also redesigned: a score card with the grade in words, coloured category scores, findings in one list (most severe first) with filters for severity and category and a search box, coverage bars, and a **Refresh** button.
- The panel and the dashboard use the Brekquater brand: ivory and charcoal surfaces, gold accents, section labels in spaced capitals, and the Brekquater mark. Severity and score colours are unchanged.
- The page at `/brekquater/api` is now a dashboard: operations listed by tag with their finding counts, a view per operation, and a theme switch (System, Light, Dark).

### Fixed

- Request bodies shared through `components/requestBodies` were not checked: rules that read request bodies, schemas or examples, and the breaking-change rules, skipped them. A finding about a schema or an example in such a body points to `components/requestBodies`, once however many operations use it. Scores can change.
- A test report that two configured locations lead to is read once, not counted twice.
- Schemas and examples written in responses and parameters shared through `components` were not checked. A finding about one points to `components`, once however often it is used. Scores can change.
- In an OpenAPI 3.0 file, `BQ-DOC-009` did not report an example or default of the wrong type, such as text for an integer.
- In an OpenAPI 3.0 file, `BQ-DOC-007` could say a JSON body shows no example when a property's example had the wrong type.
- An OpenAPI file with an `enum` value that cannot be read as its type, such as text for an integer, was rejected as unreadable. It is now assessed without that value.

## [0.1.0] - 2026-11-21

The first release. Everything below is new.

### Added

**In your application**

- One dependency, `brekquater-api-spring-boot-starter`, for Spring Boot 4.1 with Spring MVC and springdoc-openapi 3.2, on Java 17, 21 and 25.
- An API maturity panel inside Swagger UI: the score, a grade, a security rating, a score per category, and the findings grouped by severity, each with its location, a Spring-specific fix and a link to its rule page. Light and dark themes.
- The same panel as a page of its own at `/brekquater/api`, and the assessment as versioned JSON (`schemaVersion` 1) at `/brekquater/api/assessment`.
- Scoring as a weighted pass rate in the style of the OpenSSF Scorecard, with categories that could not be assessed left out instead of counted as perfect. Any blocker finding caps the grade at F.
- Strict mode (`brekquater.api.strict=true`): blocker findings stop startup before the web server accepts connections, so a `@SpringBootTest` fails in CI. Off by default.

**Rules**

- 25 rules, each with a documentation page: design (`BQ-API-001` to `005`, `BQ-DES-001`, `002`), documentation (`BQ-DOC-001` to `004`), security (`BQ-SEC-001`, `002`), errors (`BQ-ERR-001`, `002`), naming (`BQ-NAM-001` to `003`), testing (`BQ-TST-001` to `003`) and known vulnerabilities (`BQ-VUL-001` to `004`). See `docs/rules/index.md`.
- Opt-outs per operation with `x-brekquater-ignore`, and per application by rule ID.
- Your own rules: declare a `Rule` bean and it runs next to the built-in ones.

**Build evidence**

- Reads the JaCoCo, Surefire, Failsafe, OSV-Scanner and OWASP Dependency-Check reports your build already writes, from Maven's default locations or configured paths. It never calls a vulnerability database itself. See `docs/reports.md`.

**Safety**

- The panel and endpoints exist only in the `dev` and `local` profiles unless `brekquater.api.panel.mode` says otherwise. `authenticated` mode checks Spring Security's context without registering or changing a filter chain.
- A startup warning when Swagger UI or a public assessment is reachable outside those profiles.
- No outbound network calls, no telemetry, no stack traces or secrets in responses. Report files are named by file name only.

**Configuration**

- `brekquater.api.*` properties with IDE metadata and validation: an invalid value stops startup with a report that names the property and the fix. See `docs/configuration.md`.

**Project**

- A demo application whose `good` profile passes every rule and whose `bad` profile breaks every rule a springdoc application can break, with made-up sample reports.
- Documentation site, CI on Java 17, 21 and 25, a DCO check, OpenSSF Scorecard, Dependabot, and a release workflow that signs and uploads to Maven Central only on an approved, tagged run.

### Security

- Built against Jackson 3.3.0 and 2.23.0, which include the fix for CVE-2026-110879 (CVSS 9.8, fixed in 3.1.8 and 2.21.8). Spring Boot 4.1.2 still manages 3.1.7 and 2.21.7, and an application's own Spring Boot version decides which Jackson it runs. Until a Spring Boot release manages the fixed versions, set them in your build, for example with the properties `jackson-bom.version` and `jackson-2-bom.version` when you use `spring-boot-starter-parent`.

[Unreleased]: https://github.com/brekquater/brekquater-api-spring-boot-starter/compare/v0.4.0...HEAD
[0.4.0]: https://github.com/brekquater/brekquater-api-spring-boot-starter/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/brekquater/brekquater-api-spring-boot-starter/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/brekquater/brekquater-api-spring-boot-starter/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/brekquater/brekquater-api-spring-boot-starter/releases/tag/v0.1.0
