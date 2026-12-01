// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.SkippedRule;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.scoring.Score;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The lines the goal prints about an assessment. */
final class ConsoleSummary {

    private ConsoleSummary() {}

    static String headline(Assessment assessment) {
        return "API assessment: " + describe(assessment.score()) + "; "
                + counts(assessment.result().findings()) + ".";
    }

    static String line(Finding finding) {
        return finding.severity() + " " + finding.ruleId() + " at " + finding.evidence().location() + ": "
                + finding.message() + " " + finding.docUrl();
    }

    /** Says how many rules did not run for lack of an input, and which inputs those are. */
    static Optional<String> notRun(List<SkippedRule> skipped) {
        String inputs = skipped.stream()
                .map(rule -> rule.missingInput().name())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));
        return skipped.isEmpty()
                ? Optional.empty()
                : Optional.of("Rules that did not run for lack of an input: " + skipped.size() + " (" + inputs + ").");
    }

    private static String describe(Score score) {
        return score.grade()
                .map(grade -> "score " + score.overall().orElseThrow() + " of 100, grade " + grade)
                .orElse("no score");
    }

    private static String counts(List<Finding> findings) {
        return Stream.of(Severity.values())
                .map(severity -> findings.stream().filter(finding -> finding.severity() == severity).count()
                        + " " + severity)
                .collect(Collectors.joining(", "));
    }
}
