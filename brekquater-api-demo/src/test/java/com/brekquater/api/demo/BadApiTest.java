// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.RuleRegistry;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"local", "bad"})
class BadApiTest {

    @LocalServerPort
    private int port;

    // springdoc renames duplicate operationIds after every customizer has run, so a springdoc application cannot
    // produce this finding; the duplicate shows up as BQ-API-002 instead. The rule's own tests cover it.
    private static final String UNREACHABLE_WITH_SPRINGDOC = "BQ-API-004";

    // The sample report breaks an architecture rule (BQ-ARC-001), so it cannot also lack an architecture test.
    private static final String UNREACHABLE_WITH_A_BROKEN_ARCHITECTURE_TEST = "BQ-ARC-002";

    // The sample API has two major versions in its paths, and BQ-DOC-014 is checked only when they all agree.
    private static final String UNREACHABLE_WITH_SEVERAL_PATH_VERSIONS = "BQ-DOC-014";

    // BQ-SEC-009 reports an API that documents no 429, and BQ-ERR-007 one that documents a 429 without a retry hint,
    // so one document cannot break both. The sample breaks BQ-SEC-009; the rule's own tests cover BQ-ERR-007.
    private static final String UNREACHABLE_WITH_ANOTHER_BROKEN_RULE = "BQ-ERR-007";

    @Test
    void breaksEveryRuleThatASpringdocApplicationCanBreak() {
        JsonNode findings = new DemoHttpClient(port).assessment().get("findings");

        List<String> brokenRules = StreamSupport.stream(findings.spliterator(), false)
                .map(finding -> finding.get("ruleId").asString())
                .distinct()
                .toList();
        List<String> breakableRules = RuleRegistry.fromServiceLoader().ids().stream()
                .filter(ruleId -> !ruleId.equals(UNREACHABLE_WITH_SPRINGDOC))
                .filter(ruleId -> !ruleId.equals(UNREACHABLE_WITH_A_BROKEN_ARCHITECTURE_TEST))
                .filter(ruleId -> !ruleId.equals(UNREACHABLE_WITH_SEVERAL_PATH_VERSIONS))
                .filter(ruleId -> !ruleId.equals(UNREACHABLE_WITH_ANOTHER_BROKEN_RULE))
                .toList();
        assertThat(brokenRules).containsExactlyInAnyOrderElementsOf(breakableRules);
    }

    @Test
    void flagsTheUnsecuredOperationsAsBlockers() {
        JsonNode assessment = new DemoHttpClient(port).assessment();

        assertThat(assessment.get("blockers").asInt()).isPositive();
        assertThat(assessment.get("securityRating").asString()).isEqualTo("E");
        assertThat(assessment.get("score").get("grade").asString()).isEqualTo("F");
    }

    @Test
    void everyFindingLinksToItsRulePage() {
        JsonNode findings = new DemoHttpClient(port).assessment().get("findings");

        assertThat(findings).allSatisfy(finding -> assertThat(finding.get("docUrl").asString())
                .isEqualTo("https://starter.brekquater.com/api/rules/" + finding.get("ruleId").asString()));
    }

    @Test
    void documentFindingsPointIntoTheDocumentAndReportFindingsNameNoDirectory() {
        JsonNode findings = new DemoHttpClient(port).assessment().get("findings");

        assertThat(findings)
                .filteredOn(finding -> source(finding).equals("OPENAPI"))
                .allSatisfy(finding -> assertThat(location(finding)).startsWith("/"));
        assertThat(findings)
                .filteredOn(finding -> !source(finding).equals("OPENAPI"))
                .isNotEmpty()
                .allSatisfy(finding -> assertThat(location(finding)).doesNotContain("samples"));
    }

    @Test
    void namesTheSampleReportsByFileNameOnly() {
        JsonNode inputs = new DemoHttpClient(port).assessment().get("inputs");

        assertThat(inputs)
                .filteredOn(input -> input.has("file"))
                .extracting(input -> input.get("file").asString())
                .containsExactly("jacoco.xml", "bad", "osv-scanner.json", "openapi-baseline.json", "analysis.sarif");
    }

    @Test
    void blocksOnTheCriticalVulnerabilityInTheSampleReport() {
        JsonNode findings = new DemoHttpClient(port).assessment().get("findings");

        assertThat(findings)
                .filteredOn(finding -> finding.get("ruleId").asString().equals("BQ-VUL-001"))
                .singleElement()
                .satisfies(finding -> {
                    assertThat(finding.get("severity").asString()).isEqualTo("BLOCKER");
                    assertThat(finding.get("evidence").get("location").asString())
                            .isEqualTo("pkg:maven/com.example.legacy/xml-parser@1.0.0");
                    assertThat(finding.get("remediation").asString()).startsWith("Upgrade to 1.4.2 or later.");
                });
    }

    private static String source(JsonNode finding) {
        return finding.get("evidence").get("source").asString();
    }

    private static String location(JsonNode finding) {
        return finding.get("evidence").get("location").asString();
    }
}
