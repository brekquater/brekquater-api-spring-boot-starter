// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Where to look for each build report. A report that is not configured is looked for where Maven writes it,
 * relative to the working directory: the project directory under {@code ./mvnw spring-boot:run} and in IDEs.
 *
 * @param coverage the JaCoCo XML report
 * @param testResults files, or directories of {@code TEST-*.xml} files, that are all read
 * @param vulnerabilities candidate vulnerability reports, of which the first that exists is read
 * @param baseline the OpenAPI document of the last release
 * @param staticAnalysis the SARIF reports, that are all read
 */
public record ReportLocations(
        Optional<Path> coverage,
        List<Path> testResults,
        List<Path> vulnerabilities,
        Optional<Path> baseline,
        StaticAnalysisLocations staticAnalysis) {

    /** Looks nowhere, so that no build report is ever found. */
    public static final ReportLocations NONE = new ReportLocations(
            Optional.empty(), List.of(), List.of(), Optional.empty(), StaticAnalysisLocations.NONE);

    public ReportLocations {
        testResults = List.copyOf(testResults);
        vulnerabilities = List.copyOf(vulnerabilities);
    }

    /** Returns where Maven writes each report, and openapi-baseline.json, relative to the working directory. */
    public static ReportLocations mavenDefaults() {
        return mavenDefaults(Path.of(""), Path.of("target"));
    }

    /** Returns where Maven writes each report, and openapi-baseline.json, in a project with these directories. */
    public static ReportLocations mavenDefaults(Path projectDirectory, Path buildDirectory) {
        return new ReportLocations(
                Optional.of(buildDirectory.resolve(Path.of("site", "jacoco", "jacoco.xml"))),
                resolve(buildDirectory, "surefire-reports", "failsafe-reports"),
                resolve(buildDirectory, "osv-scanner.json", "dependency-check-report.json"),
                Optional.of(projectDirectory.resolve("openapi-baseline.json")),
                new StaticAnalysisLocations(
                        resolve(buildDirectory, "pmd.sarif.json", "spotbugsSarif.json", "sarif"), projectDirectory));
    }

    /** Returns these locations, with those of {@code defaults} for each report that has none here. */
    public ReportLocations orElse(ReportLocations defaults) {
        return new ReportLocations(
                coverage.or(defaults::coverage),
                testResults.isEmpty() ? defaults.testResults : testResults,
                vulnerabilities.isEmpty() ? defaults.vulnerabilities : vulnerabilities,
                baseline.or(defaults::baseline),
                staticAnalysis.reports().isEmpty() ? defaults.staticAnalysis : staticAnalysis);
    }

    private static List<Path> resolve(Path directory, String... names) {
        return Stream.of(names).map(directory::resolve).toList();
    }
}
