// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.SourcePlace;
import com.brekquater.api.rules.StaticAnalysis;
import java.util.List;

/**
 * Checks that the static analysis reports hold no problem of one level. The target is the code as a whole, so the
 * rule passes or fails as one; each problem is still its own finding.
 */
abstract class AnalysisLevelRule implements Rule {

    private final AnalysisLevel level;

    AnalysisLevelRule(AnalysisLevel level) {
        this.level = level;
    }

    @Override
    public final Category category() {
        return Category.CODE_QUALITY;
    }

    @Override
    public final RuleInput input() {
        return RuleInput.STATIC_ANALYSIS;
    }

    @Override
    public final RuleResult evaluate(AssessmentContext context) {
        return context.staticAnalysis().map(this::evaluate).orElse(RuleResult.notApplicable());
    }

    private RuleResult evaluate(StaticAnalysis analysis) {
        List<Finding> findings = analysis.at(level).stream()
                .map(issue -> Finding.of(this, new Evidence(RuleInput.STATIC_ANALYSIS, location(issue.source())),
                        explain(issue)))
                .toList();
        return RuleResult.of(1, findings);
    }

    private static String location(SourcePlace source) {
        boolean hasLine = !source.path().isEmpty() && source.line() > 0;
        return hasLine ? source.path() + ":" + source.line() : source.path();
    }

    private static Explanation explain(AnalysisIssue issue) {
        String message = issue.tool() + " " + issue.toolRule() + ": " + issue.message();
        String remediation = issue.helpUrl()
                .map(url -> "See " + url)
                .orElse("Fix it, or suppress it in " + issue.tool() + ".");
        return new Explanation(message, remediation);
    }
}
