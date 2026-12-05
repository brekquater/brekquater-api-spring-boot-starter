// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.SourcePlace;
import java.util.List;

/**
 * Base for rules over static analysis reports (Template Method pattern). The target is the code as a whole, so a rule
 * passes or fails as one; each problem is still its own finding. A subclass says which problems are its own.
 */
abstract class StaticAnalysisRule implements Rule {

    @Override
    public final RuleInput input() {
        return RuleInput.STATIC_ANALYSIS;
    }

    @Override
    public final RuleResult evaluate(AssessmentContext context) {
        return context.staticAnalysis()
                .map(analysis -> result(findings(analysis.issues())))
                .orElse(RuleResult.notApplicable());
    }

    abstract boolean reports(AnalysisIssue issue);

    RuleResult result(List<Finding> findings) {
        return RuleResult.of(1, findings);
    }

    private List<Finding> findings(List<AnalysisIssue> issues) {
        return issues.stream()
                .filter(this::reports)
                .map(issue -> Finding.of(this, new Evidence(RuleInput.STATIC_ANALYSIS, location(issue.source())),
                        explain(issue)))
                .toList();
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
