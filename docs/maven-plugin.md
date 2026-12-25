---
description: Run the Brekquater API rules in a Maven build, without starting the application, and fail the build for the severities you choose.
---

# Maven plugin

`brekquater-api-maven-plugin` runs the same rules and scoring as the starter against an OpenAPI file, during your build. It never starts your application. You can use it with or without the starter.

## Set it up

```xml
<plugin>
  <groupId>com.brekquater</groupId>
  <artifactId>brekquater-api-maven-plugin</artifactId>
  <version><!-- the same version as the starter --></version>
  <executions>
    <execution>
      <goals>
        <goal>check</goal>
      </goals>
    </execution>
  </executions>
  <configuration>
    <failOn>MAJOR</failOn>
  </configuration>
</plugin>
```

The `check` goal runs in the `verify` phase, after your tests. It prints the score and the findings, and writes `target/brekquater-api-report.json`, in the same format as the starter's assessment endpoint. It needs Java 17 or later and Maven 3.9.

The findings are printed once for each rule, with the fix, so the output is enough to act on, for a person or for an AI agent you ask to fix them. A rule's fix and page are written once, then one line for each place that needs it:

```text
MINOR BQ-DOC-001 x2: Operation has no summary or description.
  fix: Add @Operation(summary = "...") to the controller method.
  doc: https://starter.brekquater.com/api/rules/BQ-DOC-001
  - GET /orders (listOrders)
  - POST /orders (createOrder)
```

A place in your OpenAPI document is written as the method and path, followed by its `operationId` in brackets. springdoc takes that from the name of the controller method, so it tells you which method to open. When two methods share a name, springdoc numbers the second (`list_2`); the number is left out, because no method is called that. An operation with no `operationId` has none shown. A place inside a parameter names it, as in `GET /orders (listOrders) at parameter size`. A place in your code is a file and line. Text that your own files supply is cut to one line of at most 160 characters, and a rule that fails in more than 25 places lists the first 25. The JSON report has every one. When the build fails, its message names each failing rule with its count, for example `Findings of severity MAJOR or worse: 3 (BQ-ERR-001 x2, BQ-EVO-002 x1)`.

If you use the JaCoCo plugin, declare it before this one. Both run in `verify`, in the order they are declared, and the coverage report must be written first.

## Give it your OpenAPI document

The plugin reads `target/openapi.json` unless you set `openApiFile`. JSON and YAML both work. A missing or unreadable file fails the build, so that the check never passes without checking anything.

**If you write the specification by hand**, point to it:

```xml
<openApiFile>${project.basedir}/src/main/resources/openapi.yaml</openApiFile>
```

**If springdoc generates it from your code**, save it from a test. This one runs the application without a server port:

```java
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentTest {

    @Autowired
    MockMvc mvc;

    @Test
    void writesTheOpenApiDocument() throws Exception {
        byte[] document = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        Files.createDirectories(Path.of("target"));
        Files.write(Path.of("target", "openapi.json"), document);
    }
}
```

It needs the `spring-boot-starter-webmvc-test` test dependency. If Spring Security protects `/v3/api-docs`, permit it in the test.

**If you skip tests**, also skip the check: `mvn verify -DskipTests -Dbrekquater.skip=true`. Otherwise a clean build fails because the test did not write the document, and without `clean` the check reads the document of an earlier build.

## Check your code

The `BQ-QUA` rules and the security rules [BQ-SEC-018](rules/BQ-SEC-018.md) to [BQ-SEC-020](rules/BQ-SEC-020.md) read the [SARIF](https://docs.oasis-open.org/sarif/sarif/v2.1.0/sarif-v2.1.0.html) reports of tools such as PMD, SpotBugs and Checkstyle; the plugin runs none of them. [Build reports](reports.md#static-analysis-sarif) shows how to make each tool write one, including the newer Checkstyle that its Maven plugin needs.

Then run the tool in `verify` too, and declare it before this plugin, so that its report is written first. For PMD:

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-pmd-plugin</artifactId>
  <version>3.28.0</version>
  <executions>
    <execution>
      <phase>verify</phase>
      <goals>
        <goal>pmd</goal>
      </goals>
    </execution>
  </executions>
  <configuration>
    <format>net.sourceforge.pmd.renderers.SarifRenderer</format>
  </configuration>
</plugin>
```

For SpotBugs the goal is `spotbugs`, and for Checkstyle `checkstyle`. The plugin finds their reports where [build reports](reports.md#static-analysis-sarif) puts them; name other files or directories with `staticAnalysisReports`:

```xml
<staticAnalysisReports>
  <staticAnalysisReport>${project.build.directory}/semgrep.sarif</staticAnalysisReport>
</staticAnalysisReports>
```

Suppress a finding in your code with the tool's own mechanism; `x-brekquater-ignore` does not apply to it. `disabledRules` does.

## Show findings in GitHub

`check` also writes the findings as [SARIF 2.1.0](https://docs.oasis-open.org/sarif/sarif/v2.1.0/cs01/sarif-v2.1.0-cs01.html) to `target/brekquater-api.sarif`, which GitHub code scanning reads. In a workflow, after the build:

```yaml
permissions:
  contents: read
  security-events: write

steps:
  # ... check out, set up Java, then:
  - run: mvn verify
  - uses: github/codeql-action/upload-sarif@v4
    if: always() && hashFiles('target/brekquater-api.sarif') != ''
    with:
      sarif_file: target/brekquater-api.sarif
```

Pin the action to a commit in a real workflow. `always()` uploads the findings also when `failOn` fails the build. The `hashFiles` part skips the upload when there is no file, for example when a test failed before the check ran, so that the real failure stays the only one. With several modules, upload each module's file with its own `category`.

- **Where a finding appears:** findings about the API point to their line in the OpenAPI file; test, coverage and vulnerability findings point to the module's `pom.xml`. Paths are relative to the folder that holds `.git`.
- **Point to a committed file to see findings on your code.** If the OpenAPI file is written by hand and committed, GitHub can show each finding on its line. A file generated into `target/` is not in the repository, and [GitHub's SARIF documentation](https://docs.github.com/en/code-security/reference/code-scanning/sarif-files/sarif-support-for-code-scanning) does not say how it shows such a finding. Findings never point into Java code.
- **Findings in your code** (`BQ-QUA` and `BQ-SEC-018` to `BQ-SEC-020`) are left out of this file, because the tool's own report already holds them. To see them in GitHub, upload that report in another `upload-sarif` step, with its own `category`. GitHub places a result by its path from the repository root. SpotBugs writes paths that start at the source root, such as `com/example/Orders.java` without `src/main/java`, so its findings may not appear on your code.
- **Severity:** `BLOCKER` and `MAJOR` are errors, `MINOR` a warning, `INFO` a note. Security rules also carry GitHub's `security-severity` score.
- **Accepted findings** are in the file, marked as suppressed. GitHub's documentation does not say whether it hides suppressed results, so they may appear as alerts.

## Fail the build

`failOn` names the least serious finding that fails the build. The score never fails it.

| `failOn` | The build fails on |
|---|---|
| `NONE` (default) | nothing; findings are only printed |
| `BLOCKER` | blocker findings |
| `MAJOR` | major and blocker findings |
| `MINOR` | minor, major and blocker findings |

With any value but `NONE`, the build also fails when the check is incomplete, because that would otherwise look like an API with nothing wrong:

- a report or the baseline is there but cannot be used;
- a file or directory that the configuration names does not exist;
- the static analysis reports that the configuration names hold no scan;
- a rule serious enough to fail the build crashed.

A document with no operations passes with a warning, because a new API has none yet. If your API has operations, the warning means the file is not the one you meant to check. `accept` writes nothing for such a document.

With `NONE`, these are only warnings. A report you did not name that is simply not there is fine: its rules are listed as not run.

To accept one finding where it occurs, suppress it in the document with [`x-brekquater-ignore`](configuration.md), as with the starter. The report is written before the build fails.

## Accept what you have now

On an existing API, set `failOn` without fixing everything first: accept today's findings, and the build fails only for new ones.

```bash
mvn verify -Dbrekquater.skip=true brekquater-api:accept
```

The build runs as usual with the check skipped, so the OpenAPI document and the reports are current. Then `accept` writes every finding to `brekquater-accepted.json` in the project directory. Commit that file. Put the plugin's `<configuration>` on the plugin itself, not inside an `<execution>`, so that both goals use it.

- **Accepted findings do not fail the build.** They are still printed, marked `(accepted)`, stay in the JSON report and still count towards the score.
- **A finding is recognised by its rule, location and message.** If anything it names changes, such as one more credential in a URL, it is new and fails the build. A later version that rewords a message also makes those findings new, as do a vulnerability's new score or a new API version in `BQ-EVO-008`'s message. Accept them again.
- **A location in a list**, such as `/servers/0`, also stores a fingerprint of the item there (`item`), so a different server, parameter or schema branch in that position is new. Reordering the list or editing the item makes its findings new too.
- **A finding in your code is recognised without its line number,** so moving code changes nothing. Equal findings in a file are counted: if you accepted two, a third fails the build. The one printed as new is then the last of them in the file, which may not be the one you added. A tool message that itself names a line number makes the finding new when that line moves.
- **Coverage is the other exception:** it is recognised without its message, which changes with every percentage. Once low coverage is accepted, **it can fall further without failing the build.** Do not accept `BQ-TST-001` and `BQ-TST-002` findings if you want coverage to stay a gate.
- **`accept` replaces the file** with what it finds now, so entries for fixed findings are dropped. The check says how many entries matched nothing, and warns when some may belong to rules that did not run. Rules that lack their input, such as a vulnerability report you did not generate in this run, find nothing, so their entries are dropped too.
- **`accept` writes nothing when the assessment is incomplete**, for the same reasons that fail the check.
- **A damaged accepted file fails the build**, whatever `failOn` says.

```json
{
  "schemaVersion" : 1,
  "findings" : [ {
    "ruleId" : "BQ-ERR-001",
    "location" : "/paths/~1orders/get",
    "message" : "Operation documents no error response."
  } ]
}
```

To accept one finding for good, with the reason next to the code, use [`x-brekquater-ignore`](configuration.md) instead.

## Settings

The plugin does not read `application.yml`. If you change rules or scoring there, repeat the change in the plugin's configuration so that both give the same result.

| Parameter | Default | What it does |
|---|---|---|
| `openApiFile` | `target/openapi.json` | The document to check. An `enum` value that cannot be read as its type, such as text for an integer, is left out; no rule reports it. Also `-Dbrekquater.openApiFile=...` |
| `failOn` | `NONE` | See above; any case. Also `-Dbrekquater.failOn=...`, [unless the POM sets it](#override-a-setting-for-one-run) |
| `acceptedFile` | `brekquater-accepted.json` | The accepted findings |
| `skip` | `false` | Skips the check. Also `-Dbrekquater.skip=true` |
| `reportFile` | `target/brekquater-api-report.json` | Where the JSON report is written |
| `sarifFile` | `target/brekquater-api.sarif` | Where the SARIF file is written |
| `disabledRules` | none | Rules that do not run |
| `severityOverrides` | none | Severity by rule ID. Only security rules can become `BLOCKER` |
| `scoreWeights` | 10, 7.5, 5, 0 | Weight by severity |
| `gradeMinimums` | 90, 75, 60, 40 | Lowest score for grades `A` to `D` |
| `lineCoverage`, `branchCoverage` | 80, 70 | Coverage that `BQ-TST-001` and `BQ-TST-002` expect |
| `baseline` | `openapi-baseline.json` | Last release's document, for the [breaking-change rules](reports.md#breaking-changes-the-baseline-document) |
| `coverageReport` | `target/site/jacoco/jacoco.xml` | See [build reports](reports.md) |
| `testResults` | `target/surefire-reports`, `target/failsafe-reports` | Files or directories |
| `vulnerabilityReport` | `target/osv-scanner.json`, then `target/dependency-check-report.json` | One report |
| `staticAnalysisReports` | `target/pmd.sarif.json`, `target/spotbugsSarif.json`, `target/sarif` | SARIF files or directories, [read together](reports.md#static-analysis-sarif) |

### Override a setting for one run

As with any Maven plugin, a value written in the plugin's `<configuration>` wins over `-D`. The setup above writes `<failOn>MAJOR</failOn>`, so `-Dbrekquater.failOn=MINOR` changes nothing there. To keep a default that one run can override, leave `<failOn>` out of the plugin's configuration and set a project property instead:

```xml
<properties>
  <brekquater.failOn>MAJOR</brekquater.failOn>
</properties>
```

### Rules and scoring

```xml
<configuration>
  <disabledRules>
    <disabledRule>BQ-DOC-001</disabledRule>
  </disabledRules>
  <severityOverrides>
    <BQ-ERR-001>MINOR</BQ-ERR-001>
  </severityOverrides>
  <scoreWeights>
    <INFO>1</INFO>
  </scoreWeights>
  <gradeMinimums>
    <A>95</A>
  </gradeMinimums>
</configuration>
```

`failsafe-reports` is written during `integration-test`, which comes before `verify`, so integration test results are included.

Your own rules run too if their jar is added to the plugin's `<dependencies>` and registers them in `META-INF/services/com.brekquater.api.rules.Rule`.
