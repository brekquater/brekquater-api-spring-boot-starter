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
        ReportLocations configured = new ReportLocations(
                configured(reports.coverage()),
                paths(reports.testResults()),
                configured(reports.vulnerabilities()).stream().toList(),
                configured(reports.baseline()),
                new StaticAnalysisLocations(paths(reports.staticAnalysis()), Path.of("")));
        return configured.orElse(ReportLocations.mavenDefaults());
    }

    private static Optional<Path> configured(String location) {
        return Optional.of(location).filter(value -> !value.isBlank()).map(Path::of);
    }

    private static List<Path> paths(List<String> locations) {
        return locations.stream().map(Path::of).toList();
    }
}
