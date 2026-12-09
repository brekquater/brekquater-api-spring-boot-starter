// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.report.OperationNames;
import com.brekquater.api.rules.scoring.Score;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

class StrictModeCheckTest {

    private final AtomicReference<HttpServletRequest> requestSeen = new AtomicReference<>();
    private final OpenApiDocumentSource source = request -> {
        requestSeen.set(request);
        return Optional.empty();
    };

    @Test
    void stopsStartupWhenABlockerIsFound() {
        StrictModeCheck check =
                new StrictModeCheck(source, document -> assessmentWith(finding(Severity.BLOCKER)), application(""));

        assertThatExceptionOfType(StrictModeViolationException.class)
                .isThrownBy(check::afterSingletonsInstantiated)
                .withMessage("Strict mode stopped startup: 1 blocker finding(s) from BQ-SEC-001.");
    }

    @Test
    void letsStartupContinueWhenNoFindingIsABlocker() {
        StrictModeCheck check =
                new StrictModeCheck(source, document -> assessmentWith(finding(Severity.MAJOR)), application(""));

        assertThatNoException().isThrownBy(check::afterSingletonsInstantiated);
    }

    @Test
    void readsTheDocumentAsIfRequestedUnderTheContextPath() {
        new StrictModeCheck(source, document -> assessmentWith(), application("/shop")).afterSingletonsInstantiated();

        assertThat(requestSeen.get().getContextPath()).isEqualTo("/shop");
    }

    @Test
    void explainsWhichBlockersStoppedStartupAndHowToProceed() {
        StrictModeViolationException violation =
                new StrictModeViolationException(List.of(finding(Severity.BLOCKER)), OperationNames.NONE);

        FailureAnalysis analysis = Objects.requireNonNull(new StrictModeFailureAnalyzer().analyze(violation));

        assertThat(analysis.getDescription()).contains("found 1 blocker finding(s)", "BLOCKER BQ-SEC-001: Unprotected.");
        assertThat(analysis.getAction()).contains("x-brekquater-ignore", "brekquater.api.strict=false");
    }

    @Test
    void writesTheFixAndThePageOfEachBlockerSoNoOtherFileIsNeeded() {
        StrictModeViolationException violation =
                new StrictModeViolationException(List.of(finding(Severity.BLOCKER)), OperationNames.NONE);

        FailureAnalysis analysis = Objects.requireNonNull(new StrictModeFailureAnalyzer().analyze(violation));

        assertThat(analysis.getDescription())
                .contains("  fix: Protect it.", "  doc: https://x", "  - GET /orders");
    }

    @Test
    void namesTheControllerMethodOfEachBlockedOperation() {
        OperationNames names = OperationNames.of(ApiDocument.fromJson("""
                {"openapi":"3.1.0","info":{"title":"A","version":"1"},
                 "paths":{"/orders":{"get":{"operationId":"listOrders","responses":{"200":{"description":"OK"}}}}}}
                """, warning -> {}).orElseThrow().context());
        StrictModeViolationException violation =
                new StrictModeViolationException(List.of(finding(Severity.BLOCKER)), names);

        FailureAnalysis analysis = Objects.requireNonNull(new StrictModeFailureAnalyzer().analyze(violation));

        assertThat(analysis.getDescription()).contains("  - GET /orders (listOrders)");
    }

    @Test
    void writesTheFixOnceForBlockersOfTheSameRule() {
        List<Finding> twelve = IntStream.range(0, 12).mapToObj(index -> finding(Severity.BLOCKER)).toList();

        FailureAnalysis analysis =
                Objects.requireNonNull(new StrictModeFailureAnalyzer().analyze(
                        new StrictModeViolationException(twelve, OperationNames.NONE)));

        assertThat(analysis.getDescription()).contains("BQ-SEC-001 x12")
                .containsOnlyOnce("  fix: Protect it.");
    }

    private static StrictModeCheck.RunningApplication application(String contextPath) {
        return new StrictModeCheck.RunningApplication(contextPath, ControllerMethods.NONE);
    }

    @Test
    void namesTheControllerMethodThatServesABlockedOperation() throws Exception {
        RequestMappingHandlerMapping mapping = new RequestMappingHandlerMapping();
        mapping.registerMapping(RequestMappingInfo.paths("/orders").methods(RequestMethod.GET).build(),
                new OrdersController(), OrdersController.class.getDeclaredMethod("listOrders"));
        OpenApiDocumentSource served = request -> Optional.of(new OpenApiDocument("""
                {"openapi":"3.1.0","info":{"title":"A","version":"1"},
                 "paths":{"/orders":{"get":{"operationId":"listOrders_1","responses":{"200":{"description":"OK"}}}}}}
                """, "fingerprint"));
        StrictModeCheck check = new StrictModeCheck(served, document -> assessmentWith(finding(Severity.BLOCKER)),
                new StrictModeCheck.RunningApplication("", ControllerMethods.of(Stream.of(mapping))));

        StrictModeViolationException violation = catchThrowableOfType(
                StrictModeViolationException.class, check::afterSingletonsInstantiated);

        assertThat(new StrictModeFailureAnalyzer().analyze(violation).getDescription())
                .contains("  - GET /orders (OrdersController#listOrders)");
    }

    static final class OrdersController {
        void listOrders() {}
    }

    private static Finding finding(Severity severity) {
        return new Finding("BQ-SEC-001", severity, Category.SECURITY, "Unprotected.",
                new Evidence(RuleInput.OPENAPI, "/paths/~1orders/get"), "Protect it.", "https://x");
    }

    private static Assessment assessmentWith(Finding... findings) {
        AssessmentResult result = new AssessmentResult(
                "test", Optional.empty(), BuildReports.none(), List.of(findings), List.of(), List.of(), List.of());
        return new Assessment(result, new Score(OptionalInt.empty(), Optional.empty(), List.of()), Instant.EPOCH);
    }
}
