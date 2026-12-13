// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.FailedTest;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.TestResults;
import java.util.List;

/** BQ-ARC-001: no ArchUnit or Spring Modulith rule is broken. Each architecture test that ran is a target. */
public final class ArchitectureTestsPass implements Rule {

    @Override
    public String id() {
        return "BQ-ARC-001";
    }

    @Override
    public Severity severity() {
        return Severity.MAJOR;
    }

    @Override
    public Category category() {
        return Category.ARCHITECTURE;
    }

    @Override
    public RuleInput input() {
        return RuleInput.TEST_RESULTS;
    }

    @Override
    public RuleResult evaluate(AssessmentContext context) {
        return context.testResults()
                .filter(results -> results.architectureTests() > 0)
                .map(this::evaluate)
                .orElse(RuleResult.notApplicable());
    }

    private RuleResult evaluate(TestResults results) {
        List<Finding> findings = results.failed().stream()
                .filter(FailedTest::architectureViolation)
                .map(this::finding)
                .toList();
        return RuleResult.of(results.architectureTests(), findings);
    }

    private Finding finding(FailedTest test) {
        String subject = "Architecture test " + test.location();
        Explanation explanation = new Explanation(
                test.brokenRule().map(rule -> subject + " broke the rule \"" + rule + "\".").orElse(subject + " failed."),
                "Remove the dependency the rule forbids, or change the rule if the design changed. The test's output "
                        + "lists each place. Then run a clean build (mvn clean verify), so that no old test report is read.");
        return Finding.of(this, new Evidence(RuleInput.TEST_RESULTS, test.location()), explanation);
    }
}
