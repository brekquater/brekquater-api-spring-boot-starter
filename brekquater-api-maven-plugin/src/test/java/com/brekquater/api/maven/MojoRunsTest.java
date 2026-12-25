// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import java.util.Set;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MojoRunsTest {

    private static final String UNDOCUMENTED = """
            openapi: 3.1.0
            info: {title: Orders API, version: 1.0.0}
            paths:
              /orders:
                get:
                  responses:
                    '200':
                      description: OK
            """;

    private static final String DOCUMENTED = """
            openapi: 3.1.0
            info: {title: Orders API, version: 1.0.0}
            paths:
              /orders:
                get:
                  summary: List the orders
                  responses:
                    '200':
                      description: OK
            """;

    @TempDir
    Path project;

    private final RecordedLog log = new RecordedLog();

    @BeforeEach
    void writeTheDocument() throws IOException {
        Files.writeString(project.resolve("openapi.yaml"), UNDOCUMENTED);
    }

    private CheckMojo check(String failOn) {
        CheckMojo mojo = new CheckMojo();
        configure(mojo);
        MojoConfiguration.set(mojo, "failOn", failOn);
        MojoConfiguration.set(mojo, "skip", false);
        MojoConfiguration.set(mojo, "reportFile", project.resolve("target/report.json").toFile());
        MojoConfiguration.set(mojo, "sarifFile", project.resolve("target/report.sarif").toFile());
        MojoConfiguration.set(mojo, "pomFile", project.resolve("pom.xml").toFile());
        return mojo;
    }

    private AcceptMojo accept() {
        AcceptMojo mojo = new AcceptMojo();
        configure(mojo);
        return mojo;
    }

    private void configure(AssessingMojo mojo) {
        mojo.setLog(log);
        MojoConfiguration.set(mojo, "openApiFile", project.resolve("openapi.yaml").toFile());
        MojoConfiguration.set(mojo, "projectDirectory", project.toFile());
        MojoConfiguration.set(mojo, "buildDirectory", project.resolve("target").toFile());
        MojoConfiguration.set(mojo, "lineCoverage", 80);
        MojoConfiguration.set(mojo, "branchCoverage", 70);
    }

    @Test
    void doesNothingWhenSkipped() {
        CheckMojo mojo = check("MAJOR");
        MojoConfiguration.set(mojo, "skip", true);

        assertThatCode(mojo::execute).doesNotThrowAnyException();
        assertThat(log.infos()).containsExactly("The API check is skipped.");
        assertThat(project.resolve("target/report.json")).doesNotExist();
    }

    @Test
    void writesBothReportsAndPrintsTheAssessmentWhenNothingIsGated() throws Exception {
        check("NONE").execute();

        assertThat(project.resolve("target/report.json")).isNotEmptyFile();
        assertThat(project.resolve("target/report.sarif")).isNotEmptyFile();
        assertThat(log.infos()).anyMatch(line -> line.startsWith("API assessment: "))
                .anyMatch(line -> line.contains("BQ-DOC-001"))
                .anyMatch(line -> line.startsWith("Reports written to "));
    }

    @Test
    void namesTheControllerMethodOfEachOperationItPrints() throws Exception {
        Files.writeString(project.resolve("openapi.yaml"), """
                openapi: 3.1.0
                info: {title: Orders, version: "1.0.0"}
                paths:
                  /orders:
                    get:
                      operationId: listOrders
                      responses: {'200': {description: OK}}
                """);

        check("NONE").execute();

        assertThat(log.infos()).anyMatch(line -> line.contains("  - GET /orders (listOrders)"));
    }

    @Test
    void failsTheBuildForFindingsOfTheChosenSeverityOrWorse() {
        assertThatThrownBy(check("MINOR")::execute)
                .isInstanceOf(MojoFailureException.class)
                .hasMessageContaining("or worse");
    }

    @Test
    void refusesAFailOnThatIsNotASeverity() {
        assertThatThrownBy(check("SEVERE")::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("The plugin configuration is not valid.");
    }

    @Test
    void refusesADocumentThatIsNotThere() throws IOException {
        Files.delete(project.resolve("openapi.yaml"));

        assertThatThrownBy(check("NONE")::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("There is no OpenAPI document at ");
    }

    @Test
    void refusesADocumentThatIsNotOpenApi() throws IOException {
        Files.writeString(project.resolve("openapi.yaml"), "just: text\n");

        assertThatThrownBy(check("NONE")::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("could not be read.");
    }

    @Test
    void refusesAnAcceptedFileThatCannotBeRead() throws IOException {
        Files.writeString(project.resolve("brekquater-accepted.json"), "{ not json");

        assertThatThrownBy(check("NONE")::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("could not be read.");
    }

    @Test
    void doesNotPassAConfiguredFileThatIsNotThere() {
        CheckMojo mojo = check("MAJOR");
        MojoConfiguration.set(mojo, "coverageReport", project.resolve("missing-jacoco.xml").toFile());
        MojoConfiguration.set(mojo, "acceptedFile", project.resolve("missing-accepted.json").toFile());
        MojoConfiguration.set(mojo, "testResults", List.of(project.resolve("missing-tests").toFile()));

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoFailureException.class)
                .hasMessageContaining("The check is incomplete")
                .hasMessageContaining("missing-jacoco.xml")
                .hasMessageContaining("missing-accepted.json");
        assertThat(log.warnings()).anyMatch(line -> line.contains("which does not exist"));
    }

    @Test
    void readsReportsFromTheLocationsTheConfigurationNames() throws Exception {
        Path analysis = Files.createDirectory(project.resolve("analysis"));
        CheckMojo mojo = check("NONE");
        MojoConfiguration.set(mojo, "staticAnalysisReports", List.of(analysis.toFile()));
        MojoConfiguration.set(mojo, "vulnerabilityReport", (File) null);

        mojo.execute();

        assertThat(log.warnings()).anyMatch(line -> line.contains("hold no scan"));
    }

    @Test
    void acceptsTheFindingsOfTheProjectAndThenChecksThemAsAccepted() throws Exception {
        accept().execute();

        assertThat(project.resolve("brekquater-accepted.json")).isNotEmptyFile();
        assertThat(log.infos()).anyMatch(line -> line.startsWith("Accepted findings: "));

        log.infos().clear();
        check("MINOR").execute();

        assertThat(log.infos()).anyMatch(line -> line.contains(" (accepted)"))
                .anyMatch(line -> line.startsWith("Accepted findings, which do not fail the build: "));
    }

    @Test
    void saysWhichAcceptedEntriesNowMatchNothing() throws Exception {
        accept().execute();
        Files.writeString(project.resolve("openapi.yaml"), DOCUMENTED);
        log.infos().clear();

        check("NONE").execute();

        assertThat(log.infos()).anyMatch(line -> line.contains("Accepted entries that matched no finding: 1."));
    }

    @Test
    void writesNothingWhenTheAssessmentIsIncomplete() {
        AcceptMojo mojo = accept();
        MojoConfiguration.set(mojo, "coverageReport", project.resolve("missing-jacoco.xml").toFile());

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoFailureException.class)
                .hasMessageContaining("Nothing was written, because the assessment is incomplete");
        assertThat(project.resolve("brekquater-accepted.json")).doesNotExist();
    }

    @Test
    void writesNothingForADocumentWithNoOperations() throws IOException {
        Files.writeString(project.resolve("openapi.yaml"), """
                openapi: 3.1.0
                info: {title: Orders API, version: 1.0.0}
                paths: {}
                """);

        assertThatThrownBy(accept()::execute)
                .isInstanceOf(MojoFailureException.class)
                .hasMessageContaining("no operations");
        assertThat(project.resolve("brekquater-accepted.json")).doesNotExist();
    }

    @Test
    void reportsAnAcceptedFileThatCannotBeWritten() throws IOException {
        Path blocker = Files.writeString(project.resolve("blocker"), "a file, not a folder");
        AcceptMojo mojo = accept();
        MojoConfiguration.set(mojo, "acceptedFile", blocker.resolve("brekquater-accepted.json").toFile());

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("failed.");
    }

    @Test
    void appliesTheRuleSettingsTheConfigurationNames() throws Exception {
        CheckMojo mojo = check("NONE");
        MojoConfiguration.set(mojo, "disabledRules", Set.of("BQ-DOC-001"));
        MojoConfiguration.set(mojo, "severityOverrides", Map.of("BQ-ERR-001", "MINOR"));
        MojoConfiguration.set(mojo, "scoreWeights", Map.of("INFO", "1"));
        MojoConfiguration.set(mojo, "gradeMinimums", Map.of("A", "95"));

        mojo.execute();

        assertThat(log.infos()).noneMatch(line -> line.contains("BQ-DOC-001"));
    }

    @Test
    void failsWhenTheJsonReportCannotBeWritten() throws IOException {
        Path blocker = Files.writeString(project.resolve("blocker"), "a file, not a folder");
        CheckMojo mojo = check("NONE");
        MojoConfiguration.set(mojo, "reportFile", blocker.resolve("report.json").toFile());

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("Writing ");
    }

    @Test
    void failsWhenTheSarifReportCannotBeWritten() throws IOException {
        Path blocker = Files.writeString(project.resolve("blocker"), "a file, not a folder");
        CheckMojo mojo = check("NONE");
        MojoConfiguration.set(mojo, "sarifFile", blocker.resolve("report.sarif").toFile());

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("report.sarif failed.");
    }

    @Test
    void refusesAnAcceptedFileOfAnotherSchemaVersion() throws IOException {
        Files.writeString(project.resolve("brekquater-accepted.json"), "{\"schemaVersion\": 99, \"findings\": []}");

        assertThatThrownBy(check("NONE")::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("could not be read.");
    }

    @Test
    void readsAnAcceptedFileThatStartsWithAByteOrderMark() throws Exception {
        accept().execute();
        Path file = project.resolve("brekquater-accepted.json");
        Files.writeString(file, "﻿" + Files.readString(file));
        log.infos().clear();

        check("MINOR").execute();

        assertThat(log.infos()).anyMatch(line -> line.contains(" (accepted)"));
    }
}
