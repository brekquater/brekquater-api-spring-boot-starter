// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.files.ReportLocations;
import com.brekquater.api.rules.files.StaticAnalysisLocations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProjectReportsTest {

    @TempDir
    Path project;

    private ProjectReports reports(ReportLocations configured) {
        return new ProjectReports(configured, ProjectReports.usualLocations(project, project.resolve("out")));
    }

    @Test
    void usesTheProjectsUsualLocationsForWhatIsNotConfigured() {
        ProjectReports reports = reports(ReportLocations.NONE);

        assertThat(reports.locations().baseline()).contains(project.resolve("openapi-baseline.json"));
        assertThat(reports.locations().testResults()).containsExactly(
                project.resolve("out").resolve("surefire-reports"),
                project.resolve("out").resolve("failsafe-reports"));
        assertThat(reports.missing()).isEmpty();
    }

    @Test
    void readsStaticAnalysisFromTheBuildDirectoryAndShowsPathsFromTheProject() {
        StaticAnalysisLocations analysis = reports(ReportLocations.NONE).locations().staticAnalysis();

        assertThat(analysis.reports()).containsExactly(
                project.resolve("out").resolve("pmd.sarif.json"),
                project.resolve("out").resolve("spotbugsSarif.json"),
                project.resolve("out").resolve("sarif"));
        assertThat(analysis.projectDirectory()).isEqualTo(project);
    }

    @Test
    void saysSoWhenNamedStaticAnalysisReportsHoldNoScan() {
        ReportLocations named = new ReportLocations(Optional.empty(), List.of(), List.of(), Optional.empty(),
                new StaticAnalysisLocations(List.of(project), project));

        assertThat(reports(named).unscanned(BuildReports.none())).isPresent();
        assertThat(reports(ReportLocations.NONE).unscanned(BuildReports.none())).isEmpty();
    }

    @Test
    void reportsAMissingNamedStaticAnalysisReportOnlyAsMissing() {
        ReportLocations named = new ReportLocations(Optional.empty(), List.of(), List.of(), Optional.empty(),
                new StaticAnalysisLocations(List.of(project.resolve("nope.sarif")), project));

        assertThat(reports(named).missing()).hasSize(1);
        assertThat(reports(named).unscanned(BuildReports.none())).isEmpty();
    }

    @Test
    void listsOnlyTheConfiguredFilesThatAreNotThere() throws IOException {
        Path present = Files.writeString(project.resolve("coverage.xml"), "<report/>");
        Path absent = project.resolve("basline.json");
        ProjectReports reports = reports(new ReportLocations(
                Optional.of(present), List.of(), List.of(), Optional.of(absent), StaticAnalysisLocations.NONE));

        assertThat(reports.locations().baseline()).contains(absent);
        assertThat(reports.missing()).containsExactly(absent);
    }

    @Test
    void prefersTheConfiguredVulnerabilityReportToTheUsualOnes() {
        Path named = project.resolve("scan.json");
        ReportLocations configured = new ReportLocations(
                Optional.empty(), List.of(), List.of(named), Optional.empty(), StaticAnalysisLocations.NONE);

        assertThat(reports(configured).locations().vulnerabilities()).containsExactly(named);
        assertThat(reports(ReportLocations.NONE).locations().vulnerabilities()).hasSize(2);
    }
}
