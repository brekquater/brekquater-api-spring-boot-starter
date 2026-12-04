// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/**
 * One problem a static analysis tool found in the code.
 *
 * @param level how serious the tool said it is
 * @param tool the tool's name, such as {@code SpotBugs}
 * @param toolRule the tool's own name for the rule it checks
 * @param message what the tool said
 * @param source where it is
 * @param helpUrl the tool's page about the rule, when it gives a web address
 */
public record AnalysisIssue(
        AnalysisLevel level,
        String tool,
        String toolRule,
        String message,
        SourcePlace source,
        Optional<String> helpUrl) {

    /** Order of issues in every report: the most serious first, then by tool, rule, place and message. */
    public static final Comparator<AnalysisIssue> REPORT_ORDER = Comparator.comparing(AnalysisIssue::level)
            .thenComparing(AnalysisIssue::tool)
            .thenComparing(AnalysisIssue::toolRule)
            .thenComparing(AnalysisIssue::source)
            .thenComparing(AnalysisIssue::message);

    public AnalysisIssue {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(tool, "tool");
        Objects.requireNonNull(toolRule, "toolRule");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(helpUrl, "helpUrl");
    }
}
