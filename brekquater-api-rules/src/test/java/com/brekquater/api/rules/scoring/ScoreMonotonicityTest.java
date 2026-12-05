// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.scoring;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.RuleOutcome;
import com.brekquater.api.rules.Severity;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ScoreMonotonicityTest {

    private static final int MAXIMUM_TARGETS = 50;

    private final ScoreCalculator calculator = ScoreCalculator.riskWeighted(ScoringPolicy.defaults());

    @ParameterizedTest
    @MethodSource("outcomesBeforeAndAfterOneMoreFailure")
    void oneMoreFailureNeverRaisesTheScore(RuleOutcome before, RuleOutcome after, RuleOutcome companion) {
        assertThat(overallOf(List.of(after, companion))).isLessThanOrEqualTo(overallOf(List.of(before, companion)));
    }

    // Every severity pair, in the same and in another category, at both ends and the middle of the pass rate.
    static Stream<Arguments> outcomesBeforeAndAfterOneMoreFailure() {
        return Arrays.stream(Severity.values())
                .flatMap(severity -> companions()
                        .flatMap(companion -> IntStream.of(1, 2, 25, 49, MAXIMUM_TARGETS)
                                .mapToObj(passing -> Arguments.of(
                                        failing(severity, passing), failing(severity, passing - 1), companion))));
    }

    private static Stream<RuleOutcome> companions() {
        return Arrays.stream(Severity.values())
                .flatMap(severity -> Stream.of(Category.DESIGN, Category.SECURITY)
                        .flatMap(category -> IntStream.of(0, 1, 3)
                                .mapToObj(passing -> new RuleOutcome("BQ-TST-902", severity, category, 3, passing))));
    }

    private static RuleOutcome failing(Severity severity, int passing) {
        return new RuleOutcome("BQ-TST-901", severity, Category.DESIGN, MAXIMUM_TARGETS, passing);
    }

    private int overallOf(List<RuleOutcome> outcomes) {
        AssessmentResult result =
                new AssessmentResult(
                        "test", Optional.empty(), BuildReports.none(), List.of(), outcomes, List.of(), List.of());
        return calculator.score(result).overall().orElse(0);
    }
}
