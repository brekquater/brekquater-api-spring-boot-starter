// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.Severity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SarifReportTest {

    private static final String YAML = """
            openapi: 3.1.0
            info: {title: Orders API, version: 1.0.0}
            paths:
              /orders:
                get:
                  responses:
                    '200': {description: OK}
            """;

    @TempDir
    Path repository;

    private Path document;
    private Path pom;

    @BeforeEach
    void createAMultiModuleRepository() throws IOException {
        Files.createDirectory(repository.resolve(".git"));
        Path module = Files.createDirectories(repository.resolve("orders service"));
        document = Files.writeString(module.resolve("openapi.yaml"), YAML);
        pom = Files.writeString(module.resolve("pom.xml"), "<project/>");
    }

    private static Finding finding(Category category, RuleInput source, String location) {
        return new Finding("BQ-DOC-001", Severity.MAJOR, category, "Wrong.",
                new Evidence(source, location), "Fix it.", "https://x");
    }

    private JsonNode written(Finding finding, boolean accepted) throws IOException {
        Path file = repository.resolve("target").resolve("api.sarif");
        new SarifReport(SarifPlaces.of(document, pom, warning -> {}), any -> "abc", any -> accepted)
                .write(List.of(finding), "1.0", file);
        return JsonMapper.shared().readTree(Files.readString(file)).path("runs").path(0);
    }

    @Test
    void leavesProblemsInTheCodeToTheToolsOwnFile() throws IOException {
        JsonNode run = written(finding(Category.CODE_QUALITY, RuleInput.STATIC_ANALYSIS, "src/Orders.java:3"), false);

        assertThat(run.path("results")).isEmpty();
        assertThat(run.path("tool").path("driver").path("rules")).isEmpty();
    }

    @Test
    void pointsADocumentFindingAtItsLineWithAPathFromTheRepositoryRoot() throws IOException {
        JsonNode result = written(finding(Category.DOCUMENTATION, RuleInput.OPENAPI, "/paths/~1orders/get"), false)
                .path("results").path(0);

        JsonNode place = result.path("locations").path(0).path("physicalLocation");
        assertThat(place.path("artifactLocation").path("uri").asString())
                .isEqualTo("orders%20service/openapi.yaml");
        assertThat(place.path("region").path("startLine").asInt()).isEqualTo(5);
        assertThat(result.path("partialFingerprints").path("primaryLocationLineHash").asString()).isEqualTo("abc");
        assertThat(result.has("suppressions")).isFalse();
    }

    @Test
    void pointsAFindingThatIsNotInTheDocumentAtThePom() throws IOException {
        JsonNode result = written(finding(Category.SECURITY, RuleInput.VULNERABILITIES, "pkg:maven/a/b@1"), false)
                .path("results").path(0);

        assertThat(result.path("locations").path(0).path("physicalLocation").path("artifactLocation")
                .path("uri").asString()).isEqualTo("orders%20service/pom.xml");
    }

    @Test
    void describesTheRuleFromItsPageAndScoresSecurityRules() throws IOException {
        JsonNode rule = written(finding(Category.SECURITY, RuleInput.OPENAPI, "/paths"), false)
                .path("tool").path("driver").path("rules").path(0);

        assertThat(rule.path("shortDescription").path("text").asString())
                .isEqualTo("BQ-DOC-001: Operation has a summary or description");
        assertThat(rule.path("fullDescription").path("text").asString()).startsWith("Every operation");
        assertThat(rule.path("properties").path("security-severity").asString()).isEqualTo("8.0");
    }

    @Test
    void marksAnAcceptedFindingAsSuppressed() throws IOException {
        JsonNode result = written(finding(Category.DOCUMENTATION, RuleInput.OPENAPI, "/info"), true)
                .path("results").path(0);

        assertThat(result.path("suppressions").path(0).path("kind").asString()).isEqualTo("external");
    }

    @Test
    void prefersTheProjectsOwnPomToAGeneratedOne() {
        Path generated = pom.resolveSibling(".flattened-pom.xml");

        assertThat(SarifPlaces.committedPom(pom.getParent(), generated)).isEqualTo(pom);
        assertThat(SarifPlaces.committedPom(repository.resolve("elsewhere"), generated)).isEqualTo(generated);
    }

    @Test
    void hasAPageForEveryRule() {
        assertThat(RuleRegistry.fromServiceLoader().rules())
                .extracting(Rule::id)
                .allSatisfy(id -> assertThat(RulePage.of(id)).isPresent());
    }

    private static Finding findingOf(String ruleId, Severity severity) {
        return new Finding(ruleId, severity, Category.SECURITY, "Wrong.",
                new Evidence(RuleInput.OPENAPI, "/paths"), "Fix it.", "https://x");
    }

    private JsonNode writtenRules(Finding... findings) throws IOException {
        Path file = repository.resolve("target").resolve("many.sarif");
        new SarifReport(SarifPlaces.of(document, pom, warning -> {}), any -> "abc", any -> false)
                .write(List.of(findings), "1.0", file);
        return JsonMapper.shared().readTree(Files.readString(file)).path("runs").path(0);
    }

    @Test
    void describesARuleThatHasNoPageFromItsCategory() throws IOException {
        JsonNode rule = writtenRules(findingOf("BQ-XYZ-999", Severity.MAJOR))
                .path("tool").path("driver").path("rules").path(0);

        assertThat(rule.path("shortDescription").path("text").asString()).isEqualTo("BQ-XYZ-999: security rule");
        assertThat(rule.path("fullDescription").path("text").asString()).isEqualTo("BQ-XYZ-999: security rule.");
    }

    @Test
    void listsARuleOnceHoweverManyFindingsItHas() throws IOException {
        JsonNode run = writtenRules(findingOf("BQ-DOC-001", Severity.MAJOR), findingOf("BQ-DOC-001", Severity.MAJOR));

        assertThat(run.path("results")).hasSize(2);
        assertThat(run.path("tool").path("driver").path("rules")).hasSize(1);
    }

    @Test
    void scoresEverySeverityOfASecurityRule() throws IOException {
        JsonNode rules = writtenRules(
                findingOf("BQ-SEC-001", Severity.BLOCKER),
                findingOf("BQ-SEC-002", Severity.MINOR),
                findingOf("BQ-SEC-003", Severity.INFO)).path("tool").path("driver").path("rules");

        assertThat(rules).extracting(rule -> rule.path("properties").path("security-severity").asString())
                .containsExactly("9.5", "5.0", "2.0");
    }
}
