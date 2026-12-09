// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.report.Assessment;
import com.brekquater.api.rules.report.ReportWriter;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/**
 * Checks an OpenAPI document against the API design rules, without starting the application. It prints the findings,
 * and writes the same JSON report the starter serves. It fails the build only when {@code failOn} is set: for findings
 * of those severities that were not accepted, and for anything it was meant to check but could not.
 */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VERIFY, threadSafe = true)
public final class CheckMojo extends AssessingMojo {

    /** The least serious finding that fails the build: NONE, BLOCKER, MAJOR or MINOR, in any case. */
    @Parameter(property = "brekquater.failOn", defaultValue = "NONE")
    private String failOn;

    /** Whether to skip the check. */
    @Parameter(property = "brekquater.skip", defaultValue = "false")
    private boolean skip;

    /** Where the JSON report is written. */
    @Parameter(defaultValue = "${project.build.directory}/brekquater-api-report.json")
    private File reportFile;

    /** Where the findings are written as the compact text an AI agent reads to fix them, a fraction of the JSON's size. */
    @Parameter(defaultValue = "${project.build.directory}/brekquater-api-agent.txt")
    private File agentFile;

    /** Where the findings are written as SARIF 2.1.0, for GitHub code scanning and other tools that read it. */
    @Parameter(defaultValue = "${project.build.directory}/brekquater-api.sarif")
    private File sarifFile;

    @Parameter(defaultValue = "${project.file}", readonly = true, required = true)
    private File pomFile;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("The API check is skipped.");
            return;
        }
        FailOn threshold = configured(() -> Settings.failOn(failOn));
        RuleSettings settings = ruleSettings();
        AcceptedFindings accepted = accepted(settings);
        ProjectReports reports = projectReports();
        Assessed assessed = assess(settings, reports);
        write(assessed.assessment(), reportFile, ReportWriter.json());
        write(assessed.assessment(), agentFile, ReportWriter.agent());
        Gate gate = new Gate(threshold, finding -> accepted.covers(assessed.keyOf(finding)));
        writeSarif(assessed, gate);
        AssessmentResult result = assessed.assessment().result();
        List<String> gaps = gaps(result, gate.gatedRules(settings), reports);
        print(assessed.assessment(), gate);
        ConsoleSummary.accepted(accepted, assessed.keys(), result.skippedRules()).ifPresent(getLog()::info);
        gaps.forEach(getLog()::warn);
        getLog().info("Reports written to " + reportFile + ", " + sarifFile + " and " + agentFile);
        gate.enforce(result.findings(), gaps);
    }

    private AcceptedFindings accepted(RuleSettings settings) throws MojoExecutionException {
        Path file = acceptedPath();
        try {
            return AcceptedFindings.read(file, settings.codeRules()::contains);
        } catch (IOException exception) {
            throw new MojoExecutionException(file + " could not be read. " + exception.getMessage(), exception);
        }
    }

    private List<String> gaps(AssessmentResult result, Set<String> gated, ProjectReports reports) {
        List<Path> missing = new ArrayList<>(reports.missing());
        configuredAcceptedFile().filter(file -> !Files.exists(file)).ifPresent(missing::add);
        List<String> gaps = Gaps.in(result, missing, gated::contains);
        return Stream.concat(gaps.stream(), reports.unscanned(result.reports()).stream()).toList();
    }

    private void write(Assessment assessment, File file, ReportWriter format) throws MojoExecutionException {
        Path report = file.toPath().toAbsolutePath();
        try {
            Files.createDirectories(report.getParent());
            try (Writer output = Files.newBufferedWriter(report, StandardCharsets.UTF_8)) {
                format.write(assessment, output);
            }
        } catch (IOException exception) {
            throw new MojoExecutionException("Writing " + report + " failed.", exception);
        }
    }

    private void writeSarif(Assessed assessed, Gate gate) throws MojoExecutionException {
        AssessmentResult result = assessed.assessment().result();
        try {
            Path pom = SarifPlaces.committedPom(projectPath(), pomFile.toPath());
            SarifPlaces places = SarifPlaces.of(openApiPath(), pom, getLog()::warn);
            new SarifReport(places, finding -> assessed.keyOf(finding).id(), gate.accepted())
                    .write(result.findings(), result.ruleSetVersion(), sarifFile.toPath());
        } catch (IOException exception) {
            throw new MojoExecutionException("Writing " + sarifFile + " failed.", exception);
        }
    }

    private void print(Assessment assessment, Gate gate) {
        AssessmentResult result = assessment.result();
        getLog().info(ConsoleSummary.headline(assessment));
        result.findings().forEach(finding -> print(finding, gate));
        ConsoleSummary.notRun(result.skippedRules()).ifPresent(getLog()::info);
        result.failedRules().forEach(
                failed -> getLog().warn(failed.ruleId() + " failed with " + failed.error() + " and was left out."));
    }

    private void print(Finding finding, Gate gate) {
        if (gate.fails(finding)) {
            getLog().warn(ConsoleSummary.line(finding));
        } else {
            String mark = gate.accepted().test(finding) ? "(accepted) " : "";
            getLog().info(mark + ConsoleSummary.line(finding));
        }
    }
}
