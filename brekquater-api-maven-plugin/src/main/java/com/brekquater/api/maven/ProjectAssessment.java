// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.CoverageTargets;
import com.brekquater.api.rules.RuleEngine;
import com.brekquater.api.rules.files.BuildReportFiles;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.scoring.ScoreCalculator;
import java.time.Clock;

/** Assesses one document of one project (Facade over the rules module), as the starter assesses a running app. */
final class ProjectAssessment {

    private final RuleEngine engine;
    private final ScoreCalculator calculator;
    private final Clock clock;

    ProjectAssessment(RuleEngine engine, ScoreCalculator calculator, Clock clock) {
        this.engine = engine;
        this.calculator = calculator;
        this.clock = clock;
    }

    Assessment assess(ApiDocument document, BuildReportFiles files, CoverageTargets targets) {
        AssessmentContext context = AssessmentContext.empty()
                .withReports(files.read().withBaseline(files.changesSinceBaseline(document)))
                .withCoverageTargets(targets)
                .withOpenApi(document.context());
        AssessmentResult result = engine.assess(context);
        return new Assessment(result, calculator.score(result), clock.instant());
    }
}
