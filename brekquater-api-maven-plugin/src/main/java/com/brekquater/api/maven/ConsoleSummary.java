// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.scoring.Score;
import java.util.List;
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
