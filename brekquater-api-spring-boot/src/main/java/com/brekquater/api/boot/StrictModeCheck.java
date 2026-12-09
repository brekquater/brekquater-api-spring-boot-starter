// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.report.OperationNames;
import java.util.List;
import java.util.Optional;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;

/**
 * Fails startup when the assessment has blocker findings, for teams that opt in with
 * {@code brekquater.api.strict=true}.
 *
 * <p>It runs once every singleton exists, so springdoc can already build the document, and before the web server
 * accepts connections, so a failing application never serves a request. The same check therefore fails a
 * {@code @SpringBootTest} in CI.
 */
final class StrictModeCheck implements SmartInitializingSingleton {

    private static final Log LOGGER = LogFactory.getLog(StrictModeCheck.class);

    private final OpenApiDocumentSource source;
    private final AssessmentService service;
    private final RunningApplication application;

    StrictModeCheck(OpenApiDocumentSource source, AssessmentService service, RunningApplication application) {
        this.source = source;
        this.service = service;
        this.application = application;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Optional<OpenApiDocument> document = source.fetch(StartupDocumentRequest.create(application.contextPath()));
        Assessment assessment = service.assess(document);
        if (assessment.result().document().isEmpty()) {
            LOGGER.warn("Strict mode found no OpenAPI document, so only the build reports were checked.");
        }
        List<Finding> blockers = assessment.result().findings().stream()
                .filter(finding -> finding.severity() == Severity.BLOCKER)
                .toList();
        if (!blockers.isEmpty()) {
            throw new StrictModeViolationException(blockers, namesOf(document, application.controllers()));
        }
        LOGGER.info("Strict mode found no blocker findings.");
    }

    /**
     * What strict mode knows of the application it checks.
     *
     * @param contextPath the servlet context path, which the document is requested under
     * @param controllers the controller method behind each operation
     */
    record RunningApplication(String contextPath, ControllerMethods controllers) {}

    // The assessment already warned when the document cannot be read, so a second warning would only repeat it.
    private static OperationNames namesOf(Optional<OpenApiDocument> document, ControllerMethods controllers) {
        return document.flatMap(found -> ApiDocument.fromJson(found.json(), warning -> {}))
                .map(read -> OperationNames.of(read.context(), controllers::serving))
                .orElse(OperationNames.NONE);
    }
}
