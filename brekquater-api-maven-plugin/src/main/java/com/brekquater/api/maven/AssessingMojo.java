// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.report.FindingKey;
import com.brekquater.api.rules.report.FindingKeys;
import com.brekquater.api.rules.CoverageTargets;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleEngine;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.files.BuildReportFiles;
import com.brekquater.api.rules.files.ReportLocations;
import com.brekquater.api.rules.files.StaticAnalysisLocations;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.scoring.ScoreCalculator;
import com.brekquater.api.rules.scoring.ScoringPolicy;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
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
import org.apache.maven.plugins.annotations.Parameter;

/**
 * What every goal that assesses the project shares: the inputs, the rule and score settings, and the assessment.
 * Goals must see the same findings, or what one accepts would not be what another checks.
 */
abstract class AssessingMojo extends AbstractMojo {

    /** The OpenAPI document to check, in JSON or YAML. */
    @Parameter(property = "brekquater.openApiFile", defaultValue = "${project.build.directory}/openapi.json")
    private File openApiFile;

    /**
     * The findings accepted so far, which do not fail the build. Defaults to brekquater-accepted.json in the project
     * directory. The accept goal writes it; commit it.
     */
    @Parameter
    private File acceptedFile;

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

    /**
     * SARIF reports of static analysis tools: files, or directories whose *.sarif and *.sarif.json files are read.
     * Defaults to pmd.sarif.json, spotbugsSarif.json and the sarif directory in the build directory.
     */
    @Parameter
    private List<File> staticAnalysisReports;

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

    final RuleSettings ruleSettings() throws MojoExecutionException {
        return configured(() -> new RuleSettings(
                Settings.rules(RuleRegistry.fromServiceLoader(), orEmpty(disabledRules), orEmpty(severityOverrides)),
                Settings.scoring(orEmpty(scoreWeights), orEmpty(gradeMinimums)),
                new CoverageTargets(lineCoverage, branchCoverage)));
    }

    // Wraps only the reading of settings, so that no other failure is ever blamed on them.
    static <T> T configured(Reading<T> reading) throws MojoExecutionException {
        try {
            return reading.read();
        } catch (IllegalArgumentException mistake) {
            throw new MojoExecutionException("The plugin configuration is not valid. " + mistake.getMessage(), mistake);
        }
    }

    final Assessed assess(RuleSettings settings, ProjectReports reports) throws MojoExecutionException {
        ProjectAssessment assessment = new ProjectAssessment(
                new RuleEngine(settings.rules()),
                ScoreCalculator.riskWeighted(settings.scoring()),
                Clock.systemUTC());
        BuildReportFiles files = new BuildReportFiles(reports.locations(), getLog()::warn);
        ApiDocument document = readDocument();
        return Assessed.of(assessment.assess(document, files, settings.targets()), document);
    }

    final Path projectPath() {
        return projectDirectory.toPath();
    }

    final Path openApiPath() {
        return openApiFile.toPath();
    }

    final ProjectReports projectReports() {
        ReportLocations configured = new ReportLocations(
                Optional.ofNullable(coverageReport).map(File::toPath),
                paths(testResults),
                Optional.ofNullable(vulnerabilityReport).map(File::toPath).stream().toList(),
                Optional.ofNullable(baseline).map(File::toPath),
                new StaticAnalysisLocations(paths(staticAnalysisReports), projectDirectory.toPath()));
        return new ProjectReports(
                configured, ProjectReports.usualLocations(projectDirectory.toPath(), buildDirectory.toPath()));
    }

    /** Returns the accepted findings file the configuration names, if it names one. */
    final Optional<Path> configuredAcceptedFile() {
        return Optional.ofNullable(acceptedFile).map(File::toPath);
    }

    final Path acceptedPath() {
        return configuredAcceptedFile()
                .orElseGet(() -> projectDirectory.toPath().resolve("brekquater-accepted.json"));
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

    // Maven leaves a list parameter that is not configured null or empty.
    private static List<Path> paths(List<File> files) {
        return files == null ? List.of() : files.stream().map(File::toPath).toList();
    }

    private static <T> Set<T> orEmpty(Set<T> values) {
        return values == null ? Set.of() : values;
    }

    private static <K, V> Map<K, V> orEmpty(Map<K, V> values) {
        return values == null ? Map.of() : values;
    }

    /** The rule and score settings, read and checked. */
    record RuleSettings(RuleRegistry rules, ScoringPolicy scoring, CoverageTargets targets) {

        /** Returns the IDs of the rules whose findings are problems in the code. */
        Set<String> codeRules() {
            return rules.rules().stream()
                    .filter(rule -> rule.input() == RuleInput.STATIC_ANALYSIS)
                    .map(Rule::id)
                    .collect(Collectors.toSet());
        }
    }

    /** An assessment together with the document it assessed. */
    record Assessed(Assessment assessment, ApiDocument document, FindingKeys findingKeys) {

        static Assessed of(Assessment assessment, ApiDocument document) {
            return new Assessed(assessment, document, FindingKeys.of(assessment.result().findings(), document));
        }

        FindingKey keyOf(Finding finding) {
            return findingKeys.of(finding);
        }

        List<FindingKey> keys() {
            return assessment.result().findings().stream().map(this::keyOf).toList();
        }
    }

    /** Reads one setting or a group of them. */
    @FunctionalInterface
    interface Reading<T> {
        T read();
    }
}
