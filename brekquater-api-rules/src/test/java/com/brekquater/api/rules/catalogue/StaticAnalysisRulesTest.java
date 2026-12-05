// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.evidence.SarifLog;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class StaticAnalysisRulesTest {

    private static final List<Rule> RULES =
            List.of(new NoStaticAnalysisError(), new NoStaticAnalysisWarning(), new NoStaticAnalysisNote());
    private static final String ONE_OF_EACH = """
            {"ruleId": "NullDeref", "level": "error", "message": {"text": "May be null."},
             "locations": [{"physicalLocation": {"artifactLocation": {"uri": "com/example/Orders.java"},
                                                 "region": {"startLine": 12}}}]},
            {"ruleId": "UnusedLocal", "level": "warning", "message": {"text": "Never used."},
             "locations": [{"physicalLocation": {"artifactLocation": {"uri": "com/example/Orders.java"}}}]},
            {"ruleId": "LineLength", "level": "note", "message": {"text": "Too long."}}""";

    @Test
    void eachRuleReportsTheProblemsOfItsOwnLevel() {
        AssessmentContext context = analysed(ONE_OF_EACH);

        assertThat(RULES).allSatisfy(rule -> assertThat(rule.evaluate(context).findings()).hasSize(1));
    }

    @Test
    void aFindingNamesTheToolItsRuleAndThePlace() {
        RuleResult result = new NoStaticAnalysisError().evaluate(analysed(ONE_OF_EACH));

        assertThat(result.findings()).singleElement().satisfies(finding -> {
            assertThat(finding.message()).isEqualTo("SpotBugs NullDeref: May be null.");
            assertThat(finding.evidence())
                    .isEqualTo(new Evidence(RuleInput.STATIC_ANALYSIS, "com/example/Orders.java:12"));
            assertThat(finding.remediation()).isEqualTo("Fix it, or suppress it in SpotBugs.");
        });
    }

    @Test
    void aPlaceWithoutALineIsThePathAlone() {
        RuleResult result = new NoStaticAnalysisWarning().evaluate(analysed(ONE_OF_EACH));

        assertThat(result.findings()).extracting(Finding::evidence).extracting(Evidence::location)
                .containsExactly("com/example/Orders.java");
    }

    @Test
    void findingsInOneFileAreOrderedByLineNumber() {
        AssessmentContext context = analysed(onLine(100) + "," + onLine(9) + "," + onLine(10));

        List<Finding> findings = new NoStaticAnalysisWarning().evaluate(context).findings();

        assertThat(findings.stream().sorted(Finding.REPORT_ORDER).map(finding -> finding.evidence().location()))
                .containsExactly("A.java:9", "A.java:10", "A.java:100");
    }

    @Test
    void aScanWithoutProblemsPassesEveryRule() {
        AssessmentContext context = analysed("");

        assertThat(RULES).allSatisfy(rule -> assertThat(rule.evaluate(context)).isEqualTo(RuleResult.of(1, List.of())));
    }

    @Test
    void doesNotApplyWithoutAStaticAnalysisReport() {
        assertThat(RULES).allSatisfy(
                rule -> assertThat(rule.evaluate(AssessmentContext.empty())).isEqualTo(RuleResult.notApplicable()));
    }

    private static String onLine(int line) {
        return """
                {"locations": [{"physicalLocation": {"artifactLocation": {"uri": "A.java"},
                                                    "region": {"startLine": %d}}}]}""".formatted(line);
    }

    private static AssessmentContext analysed(String results) {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "SpotBugs"}}, "results": [%s]}]}
                """.formatted(results);
        BuildReports reports = BuildReports.none().withStaticAnalysis(BuildReport.read(
                SarifLog.read(new ByteArrayInputStream(log.getBytes(StandardCharsets.UTF_8)), Path.of("")).orElseThrow(),
                new ReportFile("spotbugsSarif.json", Instant.EPOCH)));
        return AssessmentContext.empty().withReports(reports);
    }
}
