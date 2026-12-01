// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.CoverageTargets;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleEngine;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.files.BuildReportFiles;
import com.brekquater.api.rules.files.ReportLocations;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.report.ReportWriter;
import com.brekquater.api.rules.scoring.ScoreCalculator;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/**
 * Checks an OpenAPI document against the API design rules, without starting the application. It prints the findings,
 * writes the same JSON report the starter serves, and fails the build only for the severities {@code failOn} names.
 */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VERIFY, threadSafe = true)
public final class CheckMojo extends AbstractMojo {

    /** The OpenAPI document to check, in JSON or YAML. */
    @Parameter(property = "brekquater.openApiFile", defaultValue = "${project.build.directory}/openapi.json")
    private File openApiFile;

    /** The least serious finding that fails the build: NONE, BLOCKER, MAJOR or MINOR. */
    @Parameter(property = "brekquater.failOn", defaultValue = "NONE")
    private FailOn failOn;

    /** Whether to skip the check. */
    @Parameter(property = "brekquater.skip", defaultValue = "false")
    private boolean skip;

    /** Where the JSON report is written. */
    @Parameter(defaultValue = "${project.build.directory}/brekquater-api-report.json")
    private File reportFile;

    /** The OpenAPI document of the last release, which the BQ-EVO rules compare with when it exists. */
    @Parameter(defaultValue = "${project.basedir}/openapi-baseline.json")
    private File baseline;

    /** The JaCoCo XML report. */
    @Parameter(defaultValue = "${project.build.directory}/site/jacoco/jacoco.xml")
    private File coverageReport;

    /** Surefire or Failsafe XML reports: files or directories. Defaults to both directories in the build directory. */
    @Parameter
    private List<File> testResults;

    /** The OSV-Scanner or Dependency-Check JSON report. Defaults to either one in the build directory. */
    @Parameter
    private File vulnerabilityReport;

    @Parameter(defaultValue = "${project.build.directory}", readonly = true, required = true)
    private File buildDirectory;

    /** IDs of rules that do not run. */
    @Parameter
    private Set<String> disabledRules;

    /** A severity to use instead of a rule's own, keyed by rule ID. Only security rules can become BLOCKER. */
    @Parameter
    private Map<String, String> severityOverrides;

    /** How much a rule of each severity counts in the score, keyed by severity. */
    @Parameter
    private Map<String, String> scoreWeights;

    /** The lowest score for each of the grades A to D. */
    @Parameter
    private Map<String, String> gradeMinimums;

    /** The lowest acceptable line coverage, in percent. */
    @Parameter(defaultValue = "80")
    private int lineCoverage;

    /** The lowest acceptable branch coverage, in percent. */
    @Parameter(defaultValue = "70")
    private int branchCoverage;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("The API check is skipped.");
            return;
        }
        Assessment assessment = assess(readDocument());
        write(assessment);
        print(assessment);
        enforce(assessment.result().findings());
    }

    private ApiDocument readDocument() throws MojoExecutionException {
        Path file = openApiFile.toPath();
        if (!Files.isRegularFile(file)) {
            throw new MojoExecutionException("There is no OpenAPI document at " + file
                    + ". Write it before this goal runs, or set openApiFile.");
        }
        try (InputStream input = Files.newInputStream(file)) {
            return ApiDocument.read(input);
        } catch (UnreadableReportException unreadable) {
            throw new MojoExecutionException(file + " could not be read. " + unreadable.getMessage(), unreadable);
        } catch (IOException exception) {
            throw new MojoExecutionException("Reading " + file + " failed.", exception);
        }
    }

    private Assessment assess(ApiDocument document) throws MojoExecutionException {
        try {
            CoverageTargets targets = new CoverageTargets(lineCoverage, branchCoverage);
            return projectAssessment().assess(document, reportFiles(), targets);
        } catch (IllegalArgumentException mistake) {
            throw new MojoExecutionException("The plugin configuration is not valid. " + mistake.getMessage(), mistake);
        }
    }

    private ProjectAssessment projectAssessment() {
        RuleRegistry rules = Settings.rules(
                RuleRegistry.fromServiceLoader(), orEmpty(disabledRules), orEmpty(severityOverrides));
        ScoreCalculator calculator =
                ScoreCalculator.riskWeighted(Settings.scoring(orEmpty(scoreWeights), orEmpty(gradeMinimums)));
        return new ProjectAssessment(new RuleEngine(rules), calculator, Clock.systemUTC());
    }

    private BuildReportFiles reportFiles() {
        ReportLocations locations = new ReportLocations(
                Optional.of(coverageReport.toPath()),
                testResultPaths(),
                vulnerabilityReportPaths(),
                Optional.of(baseline.toPath()));
        return new BuildReportFiles(locations, getLog()::warn);
    }

    // Maven leaves a list parameter that is not configured null or empty; both mean the usual places.
    private List<Path> testResultPaths() {
        return testResults == null || testResults.isEmpty()
                ? inBuildDirectory("surefire-reports", "failsafe-reports")
                : testResults.stream().map(File::toPath).toList();
    }

    private List<Path> vulnerabilityReportPaths() {
        return vulnerabilityReport == null
                ? inBuildDirectory("osv-scanner.json", "dependency-check-report.json")
                : List.of(vulnerabilityReport.toPath());
    }

    private List<Path> inBuildDirectory(String... names) {
        return Stream.of(names).map(buildDirectory.toPath()::resolve).toList();
    }

    private void write(Assessment assessment) throws MojoExecutionException {
        Path report = reportFile.toPath().toAbsolutePath();
        try {
            Files.createDirectories(report.getParent());
            try (Writer output = Files.newBufferedWriter(report, StandardCharsets.UTF_8)) {
                ReportWriter.json().write(assessment, output);
            }
        } catch (IOException exception) {
            throw new MojoExecutionException("Writing " + report + " failed.", exception);
        }
    }

    private void print(Assessment assessment) {
        getLog().info(ConsoleSummary.headline(assessment));
        assessment.result().findings().forEach(this::print);
        assessment.result().failedRules().forEach(
                failed -> getLog().warn(failed.ruleId() + " failed with " + failed.error() + " and was left out."));
        getLog().info("Report written to " + reportFile);
    }

    private void print(Finding finding) {
        if (failOn.fails(finding)) {
            getLog().warn(ConsoleSummary.line(finding));
        } else {
            getLog().info(ConsoleSummary.line(finding));
        }
    }

    private void enforce(List<Finding> findings) throws MojoFailureException {
        long failing = findings.stream().filter(failOn::fails).count();
        if (failing > 0) {
            throw new MojoFailureException("Findings of severity " + failOn + " or worse: " + failing
                    + ". Fix or suppress them, or change failOn.");
        }
    }

    private static <T> Set<T> orEmpty(Set<T> values) {
        return values == null ? Set.of() : values;
    }

    private static <K, V> Map<K, V> orEmpty(Map<K, V> values) {
        return values == null ? Map.of() : values;
    }
}
