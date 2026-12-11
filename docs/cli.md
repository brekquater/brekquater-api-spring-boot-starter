---
description: Check an OpenAPI file against the Brekquater API rules from the command line, in Gradle builds, commit hooks or a coding agent's shell.
---

# Command line

`brekquater-api-cli` runs the same rules and scoring as the starter against an OpenAPI file, from the command line. Use it where the [Maven plugin](maven-plugin.md) does not reach: a Gradle build, a commit hook, a CI job in any language, or a coding agent that runs shell commands. It needs Java 17 or later and nothing else.

## Get it

Download `brekquater-api-cli-<version>-all.jar` from Maven Central, under `com/brekquater/brekquater-api-cli/<version>/`. The `-all` jar holds everything it needs.

## Run it

```bash
java -jar brekquater-api-cli-<version>-all.jar target/openapi.json
java -jar brekquater-api-cli-<version>-all.jar openapi.yaml --fail-on MAJOR
```

It reads one file, in JSON or YAML. `--fail-on` takes `NONE` (the default), `BLOCKER`, `MAJOR` or `MINOR`, in any case.

| Exit status | Meaning |
|---|---|
| `0` | Passed, or `--fail-on` is `NONE`. |
| `1` | Findings of the `--fail-on` severity or worse, or the check was incomplete: the document has no operations, or a rule failed to run. |
| `2` | Nothing was checked: the arguments are wrong, or the file is missing or is not OpenAPI. |

## What it prints

The score, then each rule once with its fix, its page and the places that need it, as the Maven plugin prints them:

```text
API assessment: score 64 of 100, grade F.
BLOCKER BQ-SEC-001: Operation declares no security and is not marked public.
  fix: Add @SecurityRequirement(name = "...") to the operation or declare security for the whole API on the OpenAPI bean. If the operation is public on purpose, mark it with the extension x-brekquater-public: true.
  doc: https://starter.brekquater.com/api/rules/BQ-SEC-001
  - GET /orders (listOrders)
```

A place names the controller method from the operation's `operationId`. Findings go to standard output; the verdict and any problem go to standard error. Hand the output to a coding agent as it is: each fix is written once, however many places need it.

## With Gradle

Write the document with the [springdoc Gradle plugin](https://github.com/springdoc/springdoc-openapi-gradle-plugin), then run the jar after it:

```kotlin
repositories {
    mavenCentral()
}

val apiCheck by configurations.creating

dependencies {
    // The -all jar holds everything it needs, so nothing else goes on the class path.
    apiCheck("com.brekquater:brekquater-api-cli:<version>:all") { isTransitive = false }
}

tasks.register<JavaExec>("checkApi") {
    dependsOn("generateOpenApiDocs")
    classpath = apiCheck
    mainClass = "com.brekquater.api.cli.BrekquaterApiCli"
    args(layout.buildDirectory.file("openapi.json").get().asFile.path, "--fail-on", "MAJOR")
}
```

## What it does not do yet

The command line checks the document only. Build reports (coverage, test results, vulnerabilities, static analysis), a baseline, accepted findings, rule settings and the JSON and SARIF reports are in the [Maven plugin](maven-plugin.md) and the starter. Ask in an issue if you need one of them here.
