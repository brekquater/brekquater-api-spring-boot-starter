// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.ReportStatus;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BuildReportFilesTest {

    private static final String JACOCO = """
            <report name="orders"><counter type="LINE" missed="1" covered="9"/></report>""";
    private static final String PASSING_SUITE = """
            <testsuite name="A"><testcase name="one" classname="A"/></testsuite>""";
    private static final String FAILING_SUITE = """
            <testsuite name="B"><testcase name="two" classname="B"><failure/></testcase></testsuite>""";
    private static final String OSV_SCANNER = """
            {"results": []}""";

    @TempDir
    Path project;

    @Test
    void findsNothingWhenNoReportExists() {
        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.coverage().status()).isEqualTo(ReportStatus.MISSING);
        assertThat(reports.testResults().status()).isEqualTo(ReportStatus.MISSING);
        assertThat(reports.vulnerabilities().status()).isEqualTo(ReportStatus.MISSING);
    }

    @Test
    void readsTheCoverageReportAndNamesItByFileNameOnly() throws IOException {
        Instant written = Instant.parse("2026-11-13T09:58:00Z");
        Path report = write("target/site/jacoco/jacoco.xml", JACOCO);
        Files.setLastModifiedTime(report, FileTime.from(written));

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.coverage().status()).isEqualTo(ReportStatus.READ);
        assertThat(reports.coverage().file()).contains(new ReportFile("jacoco.xml", written));
    }

    @Test
    void combinesEveryTestReportInTheSurefireAndFailsafeDirectories() throws IOException {
        write("target/surefire-reports/TEST-A.xml", PASSING_SUITE);
        write("target/surefire-reports/A.txt", "not a report");
        write("target/failsafe-reports/TEST-B.xml", FAILING_SUITE);

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.testResults().content()).hasValueSatisfying(results -> {
            assertThat(results.tests()).isEqualTo(2);
            assertThat(results.failed()).hasSize(1);
        });
        assertThat(reports.testResults().file().map(ReportFile::name)).contains("surefire-reports, failsafe-reports");
    }

    @Test
    void readsTheFirstVulnerabilityReportThatExists() throws IOException {
        write("target/dependency-check-report.json", "{\"reportSchema\": \"1.1\", \"dependencies\": []}");

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.vulnerabilities().file().map(ReportFile::name)).contains("dependency-check-report.json");
    }

    @Test
    void marksAMalformedReportAsUnreadableAndKeepsItsName() throws IOException {
        write("target/osv-scanner.json", "{\"results\": [");

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.vulnerabilities().status()).isEqualTo(ReportStatus.UNREADABLE);
        assertThat(reports.vulnerabilities().file().map(ReportFile::name)).contains("osv-scanner.json");
    }

    @Test
    void warnsAboutAnUnreadableReportByFileNameOnly() throws IOException {
        write("target/osv-scanner.json", "{\"results\": [");
        List<String> warnings = new ArrayList<>();

        new BuildReportFiles(defaults(), warnings::add).read();

        assertThat(warnings).singleElement().asString()
                .contains("osv-scanner.json")
                .doesNotContain(project.toString());
    }

    @Test
    void marksAllTestResultsAsUnreadableWhenOneTestReportIsBroken() throws IOException {
        write("target/surefire-reports/TEST-A.xml", PASSING_SUITE);
        write("target/surefire-reports/TEST-B.xml", "<testsuite>");

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.testResults().status()).isEqualTo(ReportStatus.UNREADABLE);
    }

    @Test
    void refusesAReportLargerThan50Megabytes() throws IOException {
        Path report = write("target/osv-scanner.json", OSV_SCANNER);
        try (RandomAccessFile file = new RandomAccessFile(report.toFile(), "rw")) {
            file.setLength(BuildReportFiles.MAXIMUM_BYTES + 1);
        }

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.vulnerabilities().status()).isEqualTo(ReportStatus.UNREADABLE);
    }

    @Test
    void readsReportsFromConfiguredLocations() throws IOException {
        write("build/coverage.xml", JACOCO);
        write("build/results.xml", PASSING_SUITE);
        write("build/scan.json", OSV_SCANNER);
        ReportLocations configured = new ReportLocations(
                Optional.of(project.resolve("build/coverage.xml")),
                List.of(project.resolve("build/results.xml")),
                List.of(project.resolve("build/scan.json")),
                Optional.empty(),
                StaticAnalysisLocations.NONE);

        BuildReports reports = filesAt(configured).read();

        assertThat(reports.coverage().status()).isEqualTo(ReportStatus.READ);
        assertThat(reports.testResults().file().map(ReportFile::name)).contains("results.xml");
        assertThat(reports.vulnerabilities().status()).isEqualTo(ReportStatus.READ);
    }

    @Test
    void theFingerprintChangesWhenAReportAppearsOrIsRewritten() throws IOException {
        BuildReportFiles files = filesAt(defaults());
        String before = files.fingerprint();
        Path report = write("target/site/jacoco/jacoco.xml", JACOCO);
        String appeared = files.fingerprint();
        Files.setLastModifiedTime(report, FileTime.from(Instant.parse("2030-01-01T00:00:00Z")));

        assertThat(appeared).isNotEqualTo(before);
        assertThat(files.fingerprint()).isNotEqualTo(appeared);
    }

    @Test
    void readsTheBaselineDocumentAsJsonFromItsDefaultLocation() throws IOException {
        write("openapi-baseline.json", """
                {"openapi": "3.0.1", "info": {"title": "Orders API", "version": "1.0.0"}, "paths": {}}
                """);

        BuildReport<ApiDocument> baseline = filesAt(defaults()).baseline();

        assertThat(baseline.content().map(api -> api.context().document().version())).contains("1.0.0");
        assertThat(baseline.file().map(ReportFile::name)).contains("openapi-baseline.json");
    }

    @Test
    void readsAConfiguredBaselineWrittenInYaml() throws IOException {
        write("build/baseline.yaml", """
                openapi: 3.1.0
                info: {title: Orders API, version: 2.0.0}
                paths:
                  /orders:
                    get: {responses: {'200': {description: OK}}}
                """);
        ReportLocations configured = new ReportLocations(
                Optional.empty(), List.of(), List.of(), Optional.of(project.resolve("build/baseline.yaml")),
                StaticAnalysisLocations.NONE);

        BuildReport<ApiDocument> baseline = filesAt(configured).baseline();

        assertThat(baseline.content().map(api -> api.context().document().operationCount())).contains(1);
    }

    @Test
    void marksABaselineThatIsNotAnOpenApiDocumentUnreadable() throws IOException {
        write("openapi-baseline.json", "{\"orders\": []}");

        assertThat(filesAt(defaults()).baseline().status()).isEqualTo(ReportStatus.UNREADABLE);
    }

    @Test
    void combinesTheStaticAnalysisReportsOfEveryDefaultLocation() throws IOException {
        write("target/pmd.sarif.json", sarif("PMD"));
        write("target/sarif/checkstyle.sarif", sarif("Checkstyle"));
        write("target/sarif/other.sarif.json", sarif("Other"));
        write("target/sarif/notes.json", "not a report");

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.staticAnalysis().content()).hasValueSatisfying(analysis ->
                assertThat(analysis.issues()).extracting(AnalysisIssue::tool)
                        .containsExactly("Checkstyle", "Other", "PMD"));
        assertThat(reports.staticAnalysis().file().map(ReportFile::name)).contains("pmd.sarif.json, sarif");
    }

    @Test
    void marksAllStaticAnalysisAsUnreadableWhenOneReportIsBroken() throws IOException {
        write("target/pmd.sarif.json", sarif("PMD"));
        write("target/spotbugsSarif.json", "{\"runs\": [");

        BuildReports reports = filesAt(defaults()).read();

        assertThat(reports.staticAnalysis().status()).isEqualTo(ReportStatus.UNREADABLE);
    }

    @Test
    void reportsStaticAnalysisAsMissingWhenNoFileHoldsAScan() throws IOException {
        write("target/pmd.sarif.json", "{\"version\": \"2.1.0\", \"runs\": []}");
        List<String> warnings = new ArrayList<>();

        BuildReports reports = new BuildReportFiles(defaults(), warnings::add).read();

        assertThat(reports.staticAnalysis().status()).isEqualTo(ReportStatus.MISSING);
        assertThat(warnings).singleElement().asString().contains("static analysis rules are skipped");
    }

    @Test
    void readsAReportOnceWhenTwoLocationsLeadToIt() throws IOException {
        Path report = write("target/sarif/checkstyle.sarif", sarif("Checkstyle"));
        StaticAnalysisLocations twice =
                new StaticAnalysisLocations(List.of(report.getParent(), report), project);
        ReportLocations locations =
                new ReportLocations(Optional.empty(), List.of(), List.of(), Optional.empty(), twice);

        BuildReports reports = filesAt(locations).read();

        assertThat(reports.staticAnalysis().content())
                .hasValueSatisfying(analysis -> assertThat(analysis.issues()).hasSize(1));
    }

    @Test
    void theFingerprintChangesWhenAStaticAnalysisReportAppears() throws IOException {
        BuildReportFiles files = filesAt(defaults());
        String before = files.fingerprint();
        write("target/spotbugsSarif.json", sarif("SpotBugs"));

        assertThat(files.fingerprint()).isNotEqualTo(before);
    }

    @Test
    void readsNothingWhenToldToLookNowhere() throws IOException {
        write("target/site/jacoco/jacoco.xml", JACOCO);

        assertThat(filesAt(ReportLocations.NONE).read()).isEqualTo(BuildReports.none());
    }

    private static String sarif(String tool) {
        return """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "%s"}},
                 "results": [{"ruleId": "R", "message": {"text": "Wrong."}}]}]}
                """.formatted(tool);
    }

    private ReportLocations defaults() {
        ReportLocations maven = ReportLocations.mavenDefaults();
        return new ReportLocations(
                maven.coverage().map(project::resolve),
                maven.testResults().stream().map(project::resolve).toList(),
                maven.vulnerabilities().stream().map(project::resolve).toList(),
                maven.baseline().map(project::resolve),
                new StaticAnalysisLocations(
                        maven.staticAnalysis().reports().stream().map(project::resolve).toList(), project));
    }

    private static BuildReportFiles filesAt(ReportLocations locations) {
        return new BuildReportFiles(locations, message -> {});
    }

    private Path write(String relativePath, String content) throws IOException {
        Path file = project.resolve(relativePath);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content);
    }
}
