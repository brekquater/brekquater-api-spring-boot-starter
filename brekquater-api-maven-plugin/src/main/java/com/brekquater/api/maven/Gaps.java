// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.DocumentSummary;
import com.brekquater.api.rules.FailedRule;
import com.brekquater.api.rules.ReportStatus;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Says what an assessment did not check although it was meant to. A quality gate must not pass over such a gap,
 * because it would look the same as an API with nothing wrong. A report that is simply not there, and was not named
 * in the configuration, is no gap.
 */
final class Gaps {

    private Gaps() {}

    /**
     * Returns one sentence for each gap.
     *
     * @param result the assessment
     * @param missing the files the configuration names that are not there
     * @param gated tells whether a rule, by its ID, could fail the build
     */
    static List<String> in(AssessmentResult result, List<Path> missing, Predicate<String> gated) {
        return Stream.of(
                        missing.stream().map(path -> "The configuration names " + path + ", which does not exist."),
                        unreadable(result.reports()),
                        failed(result.failedRules(), gated))
                .flatMap(sentences -> sentences)
                .toList();
    }

    /**
     * Returns one sentence when the document has operations no rule checks. It is not part of {@link #in}, which
     * also keeps {@code accept} from dropping findings: an operation that was never checked has none to drop.
     */
    static Stream<String> unchecked(AssessmentResult result) {
        return result.document().stream()
                .map(DocumentSummary::uncheckedOperations)
                .filter(operations -> !operations.isEmpty())
                .map(operations -> "Not checked: " + String.join(", ", operations) + ".");
    }

    /**
     * Returns one sentence when the document has no operations. It is not part of {@link #in}: a new API has none
     * yet, so the check only warns, while {@code accept} refuses, or it would drop every accepted finding.
     */
    static Stream<String> emptyDocument(AssessmentResult result) {
        return result.document().stream()
                .filter(document -> document.operationCount() == 0)
                .map(document -> "The OpenAPI document has no operations, so no operation was checked.");
    }

    private static Stream<String> unreadable(BuildReports reports) {
        return Stream.<BuildReport<?>>of(
                        reports.coverage(),
                        reports.testResults(),
                        reports.vulnerabilities(),
                        reports.baseline(),
                        reports.staticAnalysis())
                .filter(report -> report.status() == ReportStatus.UNREADABLE)
                .map(report -> report.file().orElseThrow().name()
                        + " could not be used, so the rules that need it did not run.");
    }

    private static Stream<String> failed(List<FailedRule> failedRules, Predicate<String> gated) {
        return failedRules.stream()
                .map(FailedRule::ruleId)
                .filter(gated)
                .map(ruleId -> ruleId + " failed to run.");
    }
}
