// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.List;
import java.util.stream.Stream;

/**
 * What the static analysis reports say, over every report that was read.
 *
 * @param issues every problem the tools reported; the same problem reported twice is listed twice
 */
public record StaticAnalysis(List<AnalysisIssue> issues) {

    private static final StaticAnalysis NONE = new StaticAnalysis(List.of());

    public StaticAnalysis {
        issues = issues.stream().sorted(AnalysisIssue.REPORT_ORDER).toList();
    }

    public static StaticAnalysis none() {
        return NONE;
    }

    /** Returns the issues of one level. */
    public List<AnalysisIssue> at(AnalysisLevel level) {
        return issues.stream().filter(issue -> issue.level() == level).toList();
    }

    /** Returns these results and {@code other} as one, for example the reports of two tools. */
    public StaticAnalysis plus(StaticAnalysis other) {
        return new StaticAnalysis(Stream.concat(issues.stream(), other.issues.stream()).toList());
    }
}
