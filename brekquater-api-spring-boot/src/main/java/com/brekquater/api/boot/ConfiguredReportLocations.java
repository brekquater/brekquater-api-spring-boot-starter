// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import com.brekquater.api.rules.files.ReportLocations;
import com.brekquater.api.rules.files.StaticAnalysisLocations;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Applies the {@code brekquater.api.reports.*} properties; each one that is not set keeps Maven's location. */
final class ConfiguredReportLocations {

    private ConfiguredReportLocations() {}

    static ReportLocations of(BrekquaterApiProperties.Reports reports) {
        ReportLocations maven = ReportLocations.mavenDefaults();
        return new ReportLocations(
                configured(reports.coverage()).or(maven::coverage),
                reports.testResults().isEmpty() ? maven.testResults() : paths(reports.testResults()),
                configured(reports.vulnerabilities()).map(List::of).orElse(maven.vulnerabilities()),
                configured(reports.baseline()).or(maven::baseline),
                staticAnalysis(reports.staticAnalysis(), maven.staticAnalysis()));
    }

    private static StaticAnalysisLocations staticAnalysis(List<String> configured, StaticAnalysisLocations maven) {
        return configured.isEmpty() ? maven : new StaticAnalysisLocations(paths(configured), maven.projectDirectory());
    }

    private static Optional<Path> configured(String location) {
        return Optional.of(location).filter(value -> !value.isBlank()).map(Path::of);
    }

    private static List<Path> paths(List<String> locations) {
        return locations.stream().map(Path::of).toList();
    }
}
