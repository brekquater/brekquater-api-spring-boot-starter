// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.SourcePlace;
import com.brekquater.api.rules.evidence.SarifLog;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SecurityResultRulesTest {

    private static final Rule MAJOR = new NoMajorSecurityResult();
    private static final Rule MINOR = new NoMinorSecurityResult();
    private static final Rule INFO = new NoInformationalSecurityResult();

    // The tags and levels are those SpotBugs with Find Security Bugs and PMD write for these rules.
    private static final AssessmentContext TAGGED = analysed("""
            {"id": "SQL_INJECTION_JDBC", "properties": {"tags": ["SECURITY"]}},
            {"id": "HardCodedCryptoKey", "properties": {"tags": ["Security"]}},
            {"id": "Hint", "properties": {"tags": ["security"]}}""", """
            {"ruleId": "SQL_INJECTION_JDBC", "level": "warning", "message": {"text": "a"}},
            {"ruleId": "HardCodedCryptoKey", "level": "error", "message": {"text": "b"}},
            {"ruleId": "Hint", "level": "note", "message": {"text": "c"}}""");

    private static final AssessmentContext SCORED = analysed("""
            {"id": "High", "properties": {"security-severity": "7.0"}},
            {"id": "Medium", "properties": {"security-severity": "6.9"}},
            {"id": "Low", "properties": {"security-severity": "3.9"}}""", """
            {"ruleId": "High", "level": "note", "message": {"text": "a"}},
            {"ruleId": "Medium", "level": "error", "message": {"text": "b"}},
            {"ruleId": "Low", "level": "error", "message": {"text": "c"}}""");

    @Test
    void withoutAScoreErrorsAndWarningsAreMajorAndNotesAreListed() {
        assertThat(MAJOR.evaluate(TAGGED).findings()).extracting(Finding::message)
                .containsExactly("Lint HardCodedCryptoKey: b", "Lint SQL_INJECTION_JDBC: a");
        assertThat(MINOR.evaluate(TAGGED)).isEqualTo(RuleResult.notApplicable());
        assertThat(INFO.evaluate(TAGGED).findings()).extracting(Finding::message).containsExactly("Lint Hint: c");
    }

    @Test
    void aScoreDecidesTheBandWhateverTheLevel() {
        assertThat(MAJOR.evaluate(SCORED).findings()).extracting(Finding::message).containsExactly("Lint High: a");
        assertThat(MINOR.evaluate(SCORED).findings()).extracting(Finding::message).containsExactly("Lint Medium: b");
        assertThat(INFO.evaluate(SCORED).findings()).extracting(Finding::message).containsExactly("Lint Low: c");
    }

    @Test
    void codeQualityRulesLeaveSecurityProblemsAlone() {
        List<Rule> quality =
                List.of(new NoStaticAnalysisError(), new NoStaticAnalysisWarning(), new NoStaticAnalysisNote());

        assertThat(quality).allSatisfy(rule -> assertThat(rule.evaluate(TAGGED)).isEqualTo(RuleResult.of(1, List.of())));
    }

    @Test
    void aCleanScanOrNoReportDoesNotApply() {
        assertThat(List.of(MAJOR, MINOR, INFO)).allSatisfy(rule -> {
            assertThat(rule.evaluate(analysed("", ""))).isEqualTo(RuleResult.notApplicable());
            assertThat(rule.evaluate(AssessmentContext.empty())).isEqualTo(RuleResult.notApplicable());
        });
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, 10.1, Double.NaN})
    void anIssueRefusesAScoreOutsideTheRange(double score) {
        assertThatIllegalArgumentException().isThrownBy(() -> new AnalysisIssue(AnalysisLevel.ERROR, "Lint", "R", "a",
                new SourcePlace("", 0), Optional.empty(), true, Optional.of(score)));
    }

    private static AssessmentContext analysed(String rules, String results) {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Lint", "rules": [%s]}}, "results": [%s]}]}"""
                .formatted(rules, results);
        BuildReports reports = BuildReports.none().withStaticAnalysis(BuildReport.read(
                SarifLog.read(new ByteArrayInputStream(log.getBytes(StandardCharsets.UTF_8)), Path.of("")).orElseThrow(),
                new ReportFile("lint.sarif", Instant.EPOCH)));
        return AssessmentContext.empty().withReports(reports);
    }
}
