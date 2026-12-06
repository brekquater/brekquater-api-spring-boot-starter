// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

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

    private static final Path MAVEN_COVERAGE = Path.of("target", "site", "jacoco", "jacoco.xml");
    private static final List<Path> MAVEN_TEST_RESULTS =
            List.of(Path.of("target", "surefire-reports"), Path.of("target", "failsafe-reports"));
    private static final List<Path> MAVEN_VULNERABILITIES =
            List.of(Path.of("target", "osv-scanner.json"), Path.of("target", "dependency-check-report.json"));
    private static final Path BASELINE_FILE = Path.of("openapi-baseline.json");
    private static final List<Path> MAVEN_STATIC_ANALYSIS = List.of(
            Path.of("target", "pmd.sarif.json"),
            Path.of("target", "spotbugsSarif.json"),
            Path.of("target", "sarif"));

    public ReportLocations {
        testResults = List.copyOf(testResults);
        vulnerabilities = List.copyOf(vulnerabilities);
    }

    /** Returns where Maven writes each report, and openapi-baseline.json, relative to the working directory. */
    public static ReportLocations mavenDefaults() {
        return new ReportLocations(
                Optional.of(MAVEN_COVERAGE),
                MAVEN_TEST_RESULTS,
                MAVEN_VULNERABILITIES,
                Optional.of(BASELINE_FILE),
                new StaticAnalysisLocations(MAVEN_STATIC_ANALYSIS, Path.of("")));
    }
}
