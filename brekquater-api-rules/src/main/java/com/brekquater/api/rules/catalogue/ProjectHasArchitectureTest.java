// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.TestResults;
import java.util.List;

/** BQ-ARC-002: the tests include an architecture test. The project is the single target. */
public final class ProjectHasArchitectureTest implements Rule {

    private static final String UNNAMED_REPORT = "test reports";

    @Override
    public String id() {
        return "BQ-ARC-002";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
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
                .filter(results -> results.executed() > 0)
                .map(results -> evaluate(results, context))
                .orElse(RuleResult.notApplicable());
    }

    private RuleResult evaluate(TestResults results, AssessmentContext context) {
        if (results.architectureTests() > 0) {
            return RuleResult.of(1, List.of());
        }
        return RuleResult.of(1, List.of(finding(context)));
    }

    private Finding finding(AssessmentContext context) {
        String report = context.reports().testResults().file().map(ReportFile::name).orElse(UNNAMED_REPORT);
        Explanation explanation = new Explanation(
                "No architecture test passed or reported a broken rule.",
                "Add an ArchUnit or Spring Modulith test in a class whose name ends with ArchitectureTest or "
                        + "ModularityTests, then run a clean build.");
        return Finding.of(this, new Evidence(RuleInput.TEST_RESULTS, report), explanation);
    }
}
