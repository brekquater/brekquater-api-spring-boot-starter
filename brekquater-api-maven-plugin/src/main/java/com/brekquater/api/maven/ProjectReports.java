// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.ReportStatus;
import com.brekquater.api.rules.files.ReportLocations;
import com.brekquater.api.rules.files.StaticAnalysisLocations;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Where this project's build reports and baseline are: what the plugin configuration names, and for the rest the
 * places Maven writes them. It is told apart because a file the configuration names has to exist.
 *
 * @param configured only the locations the configuration names
 * @param defaults every usual location of the project
 */
record ProjectReports(ReportLocations configured, ReportLocations defaults) {

    /** Returns the usual locations in a project with this base directory and build directory. */
    static ReportLocations usualLocations(Path projectDirectory, Path buildDirectory) {
        return new ReportLocations(
                Optional.of(buildDirectory.resolve(Path.of("site", "jacoco", "jacoco.xml"))),
                resolve(buildDirectory, "surefire-reports", "failsafe-reports"),
                resolve(buildDirectory, "osv-scanner.json", "dependency-check-report.json"),
                Optional.of(projectDirectory.resolve("openapi-baseline.json")),
                new StaticAnalysisLocations(
                        resolve(buildDirectory, "pmd.sarif.json", "spotbugsSarif.json", "sarif"), projectDirectory));
    }

    ReportLocations locations() {
        return new ReportLocations(
                configured.coverage().or(defaults::coverage),
                configured.testResults().isEmpty() ? defaults.testResults() : configured.testResults(),
                configured.vulnerabilities().isEmpty() ? defaults.vulnerabilities() : configured.vulnerabilities(),
                configured.baseline().or(defaults::baseline),
                analysisNamed() ? configured.staticAnalysis() : defaults.staticAnalysis());
    }

    /** Returns the files and directories the configuration names that are not there. */
    List<Path> missing() {
        return Stream.of(
                        configured.coverage().stream(),
                        configured.testResults().stream(),
                        configured.vulnerabilities().stream(),
                        configured.baseline().stream(),
                        configured.staticAnalysis().reports().stream())
                .flatMap(paths -> paths)
                .filter(path -> !Files.exists(path))
                .toList();
    }

    /** Whether the configuration names static analysis reports. */
    boolean analysisNamed() {
        return !configured.staticAnalysis().reports().isEmpty();
    }

    // Files that hold no scan count as no report, which must not pass for reports that were asked for by name. A named
    // file that is not there is already reported as missing.
    Optional<String> unscanned(BuildReports read) {
        boolean nothingRead = read.staticAnalysis().status() == ReportStatus.MISSING;
        boolean allThere = configured.staticAnalysis().reports().stream().allMatch(Files::exists);
        return analysisNamed() && allThere && nothingRead
                ? Optional.of("The configured static analysis reports hold no scan, so the code was not checked.")
                : Optional.empty();
    }

    private static List<Path> resolve(Path directory, String... names) {
        return Stream.of(names).map(directory::resolve).toList();
    }
}
