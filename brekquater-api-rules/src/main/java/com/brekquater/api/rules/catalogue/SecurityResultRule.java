// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.Severity;
import java.util.List;

/**
 * Base class for the rules over the security problems of static analysis reports. A tool's score decides the band;
 * without one, errors and warnings are major, because Find Security Bugs calls even SQL injection a warning.
 *
 * <p>A rule applies only when it has a finding. A report does not say reliably whether any security check ran, so
 * finding nothing must not raise the security score.
 */
abstract class SecurityResultRule extends StaticAnalysisRule {

    private static final double MAJOR_SCORE = 7;
    private static final double MINOR_SCORE = 4;

    private final Severity band;

    SecurityResultRule(Severity band) {
        this.band = band;
    }

    @Override
    public final Severity severity() {
        return band;
    }

    @Override
    public final Category category() {
        return Category.SECURITY;
    }

    @Override
    final boolean reports(AnalysisIssue issue) {
        return issue.security() && bandOf(issue) == band;
    }

    @Override
    final RuleResult result(List<Finding> findings) {
        return findings.isEmpty() ? RuleResult.notApplicable() : RuleResult.of(1, findings);
    }

    private static Severity bandOf(AnalysisIssue issue) {
        return issue.securityScore().map(SecurityResultRule::bandOfScore).orElseGet(() -> bandOf(issue.level()));
    }

    private static Severity bandOfScore(double score) {
        if (score >= MAJOR_SCORE) {
            return Severity.MAJOR;
        }
        return score >= MINOR_SCORE ? Severity.MINOR : Severity.INFO;
    }

    private static Severity bandOf(AnalysisLevel level) {
        return level == AnalysisLevel.NOTE ? Severity.INFO : Severity.MAJOR;
    }
}
