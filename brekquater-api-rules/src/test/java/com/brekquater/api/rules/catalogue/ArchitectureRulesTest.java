// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.FailedTest;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.TestResults;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArchitectureRulesTest {

    private static final FailedTest VIOLATION =
            new FailedTest("ArchitectureTest", "billingStaysOut", true, Optional.of("billing stays out"));
    private static final FailedTest MODULES =
            new FailedTest("com.example.ModulesTest", "modulesAreSound", true, Optional.empty());
    private static final FailedTest OTHER = new FailedTest("com.example.OrdersTest", "listsOrders");

    @Test
    void architectureTestsPassCountsEveryArchitectureTestAsATarget() {
        RuleResult result = new ArchitectureTestsPass().evaluate(with(new TestResults(9, 0, List.of(VIOLATION), 3)));

        assertThat(result.applicableTargets()).isEqualTo(3);
        assertThat(result.passingTargets()).isEqualTo(2);
    }

    @Test
    void architectureTestsPassNamesTheBrokenRuleWhenTheReportHasIt() {
        TestResults results = new TestResults(4, 0, List.of(VIOLATION, MODULES, OTHER), 2);

        assertThat(new ArchitectureTestsPass().evaluate(with(results)).findings())
                .extracting(Finding::message)
                .containsExactly(
                        "Architecture test ArchitectureTest#billingStaysOut broke the rule \"billing stays out\".",
                        "Architecture test com.example.ModulesTest#modulesAreSound failed.");
    }

    @Test
    void architectureTestsPassDoesNotApplyWithoutAnArchitectureTest() {
        RuleResult result = new ArchitectureTestsPass().evaluate(with(new TestResults(4, 0, List.of(OTHER))));

        assertThat(result).isEqualTo(RuleResult.notApplicable());
    }

    @Test
    void testsPassLeavesArchitectureViolationsToTheArchitectureRule() {
        TestResults results = new TestResults(9, 0, List.of(VIOLATION, OTHER), 3);

        RuleResult result = new TestsPass().evaluate(with(results));

        assertThat(result.applicableTargets()).isEqualTo(8);
        assertThat(result.findings()).extracting(finding -> finding.evidence().location())
                .containsExactly("com.example.OrdersTest#listsOrders");
    }

    @Test
    void aProjectWhoseTestsIncludeNoArchitectureTestIsToldSo() {
        RuleResult result = new ProjectHasArchitectureTest().evaluate(with(new TestResults(4, 0, List.of())));

        assertThat(result.findings())
                .singleElement()
                .satisfies(finding -> {
                    assertThat(finding.evidence().location()).isEqualTo("surefire-reports");
                    assertThat(finding.message())
                            .isEqualTo("No architecture test passed or reported a broken rule.");
                });
    }

    @Test
    void oneArchitectureTestIsEnough() {
        RuleResult result = new ProjectHasArchitectureTest().evaluate(with(new TestResults(4, 0, List.of(), 1)));

        assertThat(result.applicableTargets()).isEqualTo(1);
        assertThat(result.findings()).isEmpty();
    }

    @Test
    void neitherRuleAppliesWhenNoTestRan() {
        AssessmentContext skippedOnly = with(new TestResults(2, 2, List.of()));

        assertThat(List.of(new ArchitectureTestsPass(), new ProjectHasArchitectureTest()))
                .allSatisfy(rule -> assertThat(rule.evaluate(skippedOnly)).isEqualTo(RuleResult.notApplicable()))
                .allSatisfy(rule -> assertThat(rule.evaluate(AssessmentContext.empty()))
                        .isEqualTo(RuleResult.notApplicable()));
    }

    private static AssessmentContext with(TestResults results) {
        ReportFile file = new ReportFile("surefire-reports", Instant.EPOCH);
        return AssessmentContext.empty()
                .withReports(new BuildReports(
                        BuildReport.missing(), BuildReport.read(results, file), BuildReport.missing()));
    }
}
