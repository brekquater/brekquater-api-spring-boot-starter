// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.DocumentSummary;
import com.brekquater.api.rules.FailedRule;
import com.brekquater.api.rules.ReportFile;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GapsTest {

    private static final DocumentSummary UNCHECKED =
            new DocumentSummary("3.2.0", "Orders API", "1.0.0", 1, List.of("QUERY /orders"));
    private static final DocumentSummary ONE_OPERATION = new DocumentSummary("3.1.0", "Orders API", "1.0.0", 1);

    private static AssessmentResult result(DocumentSummary document, BuildReports reports, List<FailedRule> failed) {
        return new AssessmentResult(
                "test", Optional.of(document), reports, List.of(), List.of(), failed, List.of());
    }

    @Test
    void findsNoneWhenReportsAreSimplyNotThere() {
        AssessmentResult complete = result(ONE_OPERATION, BuildReports.none(), List.of());

        assertThat(Gaps.in(complete, List.of(), ruleId -> true)).isEmpty();
    }

    @Test
    void namesADocumentWithoutOperationsButIsNotAGapThatFailsTheCheck() {
        DocumentSummary empty = new DocumentSummary("3.1.0", "Orders API", "1.0.0", 0);
        AssessmentResult result = result(empty, BuildReports.none(), List.of());

        assertThat(Gaps.emptyDocument(result)).singleElement().asString().contains("no operations");
        assertThat(Gaps.in(result, List.of(), ruleId -> true)).isEmpty();
    }

    @Test
    void reportsAnUnreadableBaseline() {
        BuildReports reports = BuildReports.none().withBaseline(
                BuildReport.unreadable(new ReportFile("openapi-baseline.json", Instant.EPOCH)));

        assertThat(Gaps.in(result(ONE_OPERATION, reports, List.of()), List.of(), ruleId -> true))
                .singleElement().asString().startsWith("openapi-baseline.json could not be used");
    }

    @Test
    void reportsAConfiguredFileThatDoesNotExist() {
        AssessmentResult complete = result(ONE_OPERATION, BuildReports.none(), List.of());

        assertThat(Gaps.in(complete, List.of(Path.of("typo.json")), ruleId -> true))
                .singleElement().asString().contains("typo.json");
    }

    @Test
    void reportsOnlyTheCrashedRulesThatCouldFailTheBuild() {
        List<FailedRule> failed = List.of(
                new FailedRule("BQ-TST-901", "java.lang.IllegalStateException"),
                new FailedRule("BQ-TST-902", "java.lang.IllegalStateException"));

        assertThat(Gaps.in(result(ONE_OPERATION, BuildReports.none(), failed), List.of(), "BQ-TST-902"::equals))
                .containsExactly("BQ-TST-902 failed to run.");
    }

    @Test
    void namesTheOperationsThatNoRuleChecksAndNothingForAWholeDocument() {
        assertThat(Gaps.unchecked(result(UNCHECKED, BuildReports.none(), List.of())))
                .containsExactly("Not checked: QUERY /orders.");
        assertThat(Gaps.unchecked(result(ONE_OPERATION, BuildReports.none(), List.of()))).isEmpty();
    }
}
