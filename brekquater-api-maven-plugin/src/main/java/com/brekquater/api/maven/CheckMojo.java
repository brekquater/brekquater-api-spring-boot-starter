// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.CoverageTargets;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleEngine;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.files.BuildReportFiles;
import com.brekquater.api.rules.files.ReportLocations;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.report.ReportWriter;
import com.brekquater.api.rules.scoring.ScoreCalculator;
import com.brekquater.api.rules.scoring.ScoringPolicy;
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
import java.util.stream.Collectors;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/**
 * Checks an OpenAPI document against the API design rules, without starting the application. It prints the findings,
 * and writes the same JSON report the starter serves. It fails the build only when {@code failOn} is set: for findings
 * of those severities, and for anything it was meant to check but could not.
 */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VERIFY, threadSafe = true)
public final class CheckMojo extends AbstractMojo {

    /** The OpenAPI document to check, in JSON or YAML. */
    @Parameter(property = "brekquater.openApiFile", defaultValue = "${project.build.directory}/openapi.json")
    private File openApiFile;

    /** The least serious finding that fails the build: NONE, BLOCKER, MAJOR or MINOR, in any case. */
    @Parameter(property = "brekquater.failOn", defaultValue = "NONE")
    private String failOn;

    /** Whether to skip the check. */
    @Parameter(property = "brekquater.skip", defaultValue = "false")
    private boolean skip;

    /** Where the JSON report is written. */
    @Parameter(defaultValue = "${project.build.directory}/brekquater-api-report.json")
    private File reportFile;

    /**
     * The OpenAPI document of the last release, which the BQ-EVO rules compare with. Defaults to
     * openapi-baseline.json in the project directory, used when it exists.
     */
    @Parameter
    private File baseline;

    /** The JaCoCo XML report. Defaults to site/jacoco/jacoco.xml in the build directory. */
    @Parameter
    private File coverageReport;

    /** Surefire or Failsafe XML reports: files or directories. Defaults to both directories in the build directory. */
    @Parameter
    private List<File> testResults;

    /** The OSV-Scanner or Dependency-Check JSON report. Defaults to either one in the build directory. */
    @Parameter
    private File vulnerabilityReport;

    @Parameter(defaultValue = "${project.basedir}", readonly = true, required = true)
    private File projectDirectory;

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
        Configuration configuration = configuration();
        ProjectReports reports = projectReports();
        Assessment assessment = assess(readDocument(), configuration, reports);
        write(assessment);
        Outcome outcome = outcome(assessment.result(), configuration, reports);
        print(assessment, outcome, configuration.failOn());
        enforce(outcome, configuration.failOn());
    }

    // Only the settings are read here, so that no other failure is ever blamed on them.
    private Configuration configuration() throws MojoExecutionException {
        try {
            return new Configuration(
                    Settings.failOn(failOn),
                    Settings.rules(RuleRegistry.fromServiceLoader(), orEmpty(disabledRules), orEmpty(severityOverrides)),
                    Settings.scoring(orEmpty(scoreWeights), orEmpty(gradeMinimums)),
                    new CoverageTargets(lineCoverage, branchCoverage));
        } catch (IllegalArgumentException mistake) {
            throw new MojoExecutionException("The plugin configuration is not valid. " + mistake.getMessage(), mistake);
        }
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

    private Assessment assess(ApiDocument document, Configuration configuration, ProjectReports reports) {
        ProjectAssessment assessment = new ProjectAssessment(
                new RuleEngine(configuration.rules()),
                ScoreCalculator.riskWeighted(configuration.scoring()),
                Clock.systemUTC());
        BuildReportFiles files = new BuildReportFiles(reports.locations(), getLog()::warn);
        return assessment.assess(document, files, configuration.targets());
    }

    private ProjectReports projectReports() {
        ReportLocations configured = new ReportLocations(
                Optional.ofNullable(coverageReport).map(File::toPath),
                // Maven leaves a list parameter that is not configured null or empty.
                testResults == null ? List.of() : testResults.stream().map(File::toPath).toList(),
                Optional.ofNullable(vulnerabilityReport).map(File::toPath).stream().toList(),
                Optional.ofNullable(baseline).map(File::toPath));
        return new ProjectReports(
                configured, ProjectReports.usualLocations(projectDirectory.toPath(), buildDirectory.toPath()));
    }

    private static Outcome outcome(AssessmentResult result, Configuration configuration, ProjectReports reports) {
        FailOn failOn = configuration.failOn();
        Set<String> gated = configuration.rules().rules().stream()
                .filter(rule -> failOn.fails(rule.severity()))
                .map(Rule::id)
                .collect(Collectors.toSet());
        long failing = result.findings().stream().filter(finding -> failOn.fails(finding.severity())).count();
        return new Outcome(failing, Gaps.in(result, reports.missing(), gated::contains));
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

    private void print(Assessment assessment, Outcome outcome, FailOn failOn) {
        AssessmentResult result = assessment.result();
        getLog().info(ConsoleSummary.headline(assessment));
        result.findings().forEach(finding -> print(finding, failOn));
        ConsoleSummary.notRun(result.skippedRules()).ifPresent(getLog()::info);
        result.failedRules().forEach(
                failed -> getLog().warn(failed.ruleId() + " failed with " + failed.error() + " and was left out."));
        outcome.gaps().forEach(getLog()::warn);
        getLog().info("Report written to " + reportFile);
    }

    private void print(Finding finding, FailOn failOn) {
        if (failOn.fails(finding.severity())) {
            getLog().warn(ConsoleSummary.line(finding));
        } else {
            getLog().info(ConsoleSummary.line(finding));
        }
    }

    private static void enforce(Outcome outcome, FailOn failOn) throws MojoFailureException {
        if (failOn == FailOn.NONE) {
            return;
        }
        if (!outcome.gaps().isEmpty()) {
            throw new MojoFailureException("The check is incomplete, so it cannot pass with failOn " + failOn + ": "
                    + String.join(" ", outcome.gaps()) + " Findings of that severity or worse: "
                    + outcome.failingFindings() + ".");
        }
        if (outcome.failingFindings() > 0) {
            throw new MojoFailureException("Findings of severity " + failOn + " or worse: "
                    + outcome.failingFindings() + ". Fix or suppress them, or change failOn.");
        }
    }

    private static <T> Set<T> orEmpty(Set<T> values) {
        return values == null ? Set.of() : values;
    }

    private static <K, V> Map<K, V> orEmpty(Map<K, V> values) {
        return values == null ? Map.of() : values;
    }

    /** The plugin's settings, read and checked. */
    private record Configuration(FailOn failOn, RuleRegistry rules, ScoringPolicy scoring, CoverageTargets targets) {}

    /** What decides whether the build passes. */
    private record Outcome(long failingFindings, List<String> gaps) {}
}
