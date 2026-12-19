---
title: Add it to an existing service
description: One prompt for a coding agent that adds the Brekquater API starter to a Spring Boot service you already run, without changing its API.
---

# Add it to an existing service

Paste this prompt into a coding agent, such as Claude Code, opened in your service's repository. It adds the starter, records the findings you have today, and fails the build only for new ones. It does not change how your API behaves.

```text
Add the Brekquater API starter to this existing Spring Boot service.

Read first: https://starter.brekquater.com/api/getting-started, /api/configuration,
and /api/maven-plugin (or /api/cli for Gradle). Use the newest version on Maven
Central of com.brekquater:brekquater-api-spring-boot-starter.

Rules for this task:
- This API has clients. Do not change paths, methods, status codes, field names,
  validation or security rules. Report those findings to me instead.
- Do not disable a rule, suppress a finding or mark an operation public without
  asking me.
- Work on a new branch. Do not push or open a pull request without asking.

Steps:
1. Check the service: Spring Boot 4.1 or 4.2, Spring MVC, Java 17 or later. If any
   is not true, stop and tell me. Do not upgrade anything.
2. Run the existing tests and note what already fails.
3. Add the starter dependency. If the service did not use springdoc before, the
   starter brings /v3/api-docs and Swagger UI with it: turn both off by default
   (springdoc.api-docs.enabled, springdoc.swagger-ui.enabled) and on only in the
   profiles used on a developer machine. Tell me which profiles you chose, and
   check that production does not run with "dev" or "local".
4. Add a test that saves /v3/api-docs to target/openapi.json (the Maven plugin page
   shows one). Reuse the service's own test setup for its database and other
   services. Enable springdoc in the test's properties, and use
   @AutoConfigureMockMvc(addFilters = false) if security blocks the request.
5. Add brekquater-api-maven-plugin, same version as the starter, with failOn MINOR.
   With Gradle, run brekquater-api-cli after the test instead.
6. Accept today's findings, as the "Accept what you have now" section shows, and
   commit brekquater-accepted.json. Do not accept BQ-TST-001 or BQ-TST-002 findings
   if this service gates on coverage.
7. Commit a copy of target/openapi.json as openapi-baseline.json, so that later
   breaking changes are found.
8. Run the full build again. It must pass, with no test failing that passed in
   step 2.

Then report: the score and grade, the findings grouped by rule with BLOCKER and
security findings first, which of them you can fix without changing behaviour
(documentation annotations only), and which need my decision. Wait for my answer
before fixing any.
```

## After the agent finishes

- Read the BLOCKER and security findings yourself. Accepting a finding stops it failing the build; it does not fix it.
- Run the service with the `dev` or `local` profile and open `/swagger-ui.html` to see the panel. Outside those profiles the assessment is [off](configuration.md#exposure).
- If Spring Security protects Swagger UI on your machine, the panel is protected with it. The starter never changes your `SecurityFilterChain`.
