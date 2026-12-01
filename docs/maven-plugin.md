---
description: Run the Brekquater API rules in a Maven build, without starting the application, and fail the build for the severities you choose.
---

# Maven plugin

`brekquater-api-maven-plugin` runs the same rules and scoring as the starter against an OpenAPI file, during your build. It never starts your application. You can use it with or without the starter.

**Not released yet.** It will come with a later release; until then, build it from source with `./mvnw install`.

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

The `check` goal runs in the `verify` phase, after your tests. It prints the score and each finding, and writes `target/brekquater-api-report.json`, in the same format as the starter's assessment endpoint. It needs Java 17 or later and Maven 3.9.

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

## Fail the build

`failOn` names the least serious finding that fails the build. The score never fails it.

| `failOn` | The build fails on |
|---|---|
| `NONE` (default) | nothing; findings are only printed |
| `BLOCKER` | blocker findings |
| `MAJOR` | major and blocker findings |
| `MINOR` | minor, major and blocker findings |

With any value but `NONE`, the build also fails when the check is incomplete, because that would otherwise look like an API with nothing wrong:

- the document has no operations;
- a report or the baseline is there but cannot be used;
- a file or directory that the configuration names does not exist;
- a rule serious enough to fail the build crashed.

With `NONE`, these are only warnings. A report you did not name that is simply not there is fine: its rules are listed as not run.

To accept one finding where it occurs, suppress it in the document with [`x-brekquater-ignore`](configuration.md), as with the starter. The report is written before the build fails.

## Settings

The plugin does not read `application.yml`. If you change rules or scoring there, repeat the change in the plugin's configuration so that both give the same result.

| Parameter | Default | What it does |
|---|---|---|
| `openApiFile` | `target/openapi.json` | The document to check. Also `-Dbrekquater.openApiFile=...` |
| `failOn` | `NONE` | See above; any case. Also `-Dbrekquater.failOn=...` |
| `skip` | `false` | Skips the check. Also `-Dbrekquater.skip=true` |
| `reportFile` | `target/brekquater-api-report.json` | Where the JSON report is written |
| `disabledRules` | none | Rules that do not run |
| `severityOverrides` | none | Severity by rule ID. Only security rules can become `BLOCKER` |
| `scoreWeights` | 10, 7.5, 5, 0 | Weight by severity |
| `gradeMinimums` | 90, 75, 60, 40 | Lowest score for grades `A` to `D` |
| `lineCoverage`, `branchCoverage` | 80, 70 | Coverage that `BQ-TST-001` and `BQ-TST-002` expect |
| `baseline` | `openapi-baseline.json` | Last release's document, for the [breaking-change rules](reports.md#breaking-changes-the-baseline-document) |
| `coverageReport` | `target/site/jacoco/jacoco.xml` | See [build reports](reports.md) |
| `testResults` | `target/surefire-reports`, `target/failsafe-reports` | Files or directories |
| `vulnerabilityReport` | `target/osv-scanner.json`, then `target/dependency-check-report.json` | One report |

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
