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

It reads one file, in JSON or YAML. The file comes first, then any options. `--help` prints the options and `--version` the version.

| Option | What it does |
|---|---|
| `--fail-on NONE\|BLOCKER\|MAJOR\|MINOR` | The least serious finding that fails the check, in any case. `NONE` is the default. |
| `--disable BQ-XXX-001,BQ-XXX-002` | Does not run these rules. An ID no rule has is a mistake, and nothing is checked. |
| `--accepted <file>` | Where accepted findings are listed. Without it, `brekquater-accepted.json` in the working directory, if there is one. |
| `--accept` | Writes every finding there is now to that file, instead of checking. |
| `--new-only` | Prints only the findings that are not accepted. |

## Adopting it on an existing API

Accept what is there today, commit the file, and fail the build only for what is new:

```bash
java -jar brekquater-api-cli-<version>-all.jar openapi.json --accept
java -jar brekquater-api-cli-<version>-all.jar openapi.json --fail-on MINOR --new-only
```

The second command also says how many accepted findings are still there and how many accepted entries match nothing any more, which are the problems you have fixed. Run `--accept` again to drop them. The file is the one the Maven plugin reads and writes, so a project can use both: `--accept` keeps the entries of rules the command line did not run, such as those that read build reports.

| Exit status | Meaning |
|---|---|
| `0` | Passed, or `--fail-on` is `NONE`. |
| `1` | Findings of the `--fail-on` severity or worse, or the check was incomplete: a rule failed to run, or the document has operations that are not checked. |
| `2` | Nothing was checked: the arguments are wrong, or a file is missing, unreadable or cannot be written. |

A document with no operations passes with a warning, because a new API has none yet. If your API has operations, the warning means the file is not the one you meant to check. `--accept` writes nothing for such a document.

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

## With GitHub Actions

The repository is also an action. Generate the OpenAPI file in an earlier step, then:

```yaml
- uses: brekquater/brekquater-api-spring-boot-starter@v0.4.0
  with:
    document: target/openapi.json
    fail-on: MINOR
    new-only: true
```

| Input | Option it sets |
|---|---|
| `document` | The file to check. Required. |
| `fail-on` | `--fail-on`, `NONE` by default. |
| `accepted` | `--accepted` |
| `new-only` | `--new-only`, when `true`. |
| `disable` | `--disable` |

Pin it to a release tag, or to that tag's commit SHA if your organisation requires it. From `0.4.0`, a release tag downloads the released jar from Maven Central and checks its checksum; any other ref, and earlier tags, build the command line from source, which takes about a minute the first time. The runner needs Java 17 or later, which GitHub's own runners have.

From `0.5.0`, the workflow run's page shows the score and the findings, also when the check fails. The same result is in a file, whose path is the output `result-file`.

### Comment on the pull request

From `0.5.0`, a second action shows the result in one comment on the pull request, and updates that comment on every push. Your results are sent nowhere but to your own repository. The title shows the Brekquater logo, which GitHub loads from this website.

First keep the result when CI runs. Give the check an `id`, and upload its file even when the check fails:

```yaml
- id: api
  uses: brekquater/brekquater-api-spring-boot-starter@v0.5.0
  with:
    document: target/openapi.json
    fail-on: MINOR
- if: always() && steps.api.outputs.result-file != ''
  uses: actions/upload-artifact@v7
  with:
    name: brekquater-api-check
    path: ${{ steps.api.outputs.result-file }}
```

Then add a second workflow, such as `.github/workflows/api-comment.yml`. `CI` is the name of the workflow above:

```yaml
name: API comment

on:
  workflow_run:
    workflows: [CI]
    types: [completed]

permissions: {}

jobs:
  comment:
    if: github.event.workflow_run.event == 'pull_request'
    runs-on: ubuntu-latest
    permissions:
      actions: read
      pull-requests: write
    steps:
      # A build that stopped before the check left no result, and then there is nothing to show.
      - uses: actions/download-artifact@v8
        continue-on-error: true
        with:
          name: brekquater-api-check
          run-id: ${{ github.event.workflow_run.id }}
          github-token: ${{ github.token }}
      - uses: brekquater/brekquater-api-spring-boot-starter/comment@v0.5.0
```

GitHub runs this workflow only once it is on the default branch, so the first comment appears on a pull request opened or pushed to after you merge it. It is separate because it runs no code from the pull request, so the build itself needs no write access. That matters most for pull requests from forks, whose own builds may not comment.

| Input | What it is |
|---|---|
| `result-file` | The file the check wrote, `result.json` by default. |
| `token` | The workflow's own token by default, which comments as `github-actions[bot]`. Pass the token of your own GitHub App to comment under its name and logo; the App needs write access to pull requests. A personal access token does not work, because only a bot's comment is ever updated. |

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

The `query` operations and `additionalOperations` of OpenAPI 3.2 are not checked. The command line names them, and with `--fail-on` the check fails as incomplete; the Maven plugin does the same with `failOn`.

The command line checks the document only. Build reports (coverage, test results, vulnerabilities, static analysis), a baseline document for breaking changes, severity and score settings and the JSON and SARIF reports are in the [Maven plugin](maven-plugin.md) and the starter. Ask in an issue if you need one of them here.
