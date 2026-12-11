// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BrekquaterApiCliTest {

    // No security and no description: BQ-SEC-001 is a blocker, BQ-DOC-001 is minor.
    private static final String UNSECURED_ORDERS = """
            openapi: 3.1.0
            info: {title: Orders API, version: 1.0.0}
            paths:
              /orders:
                get:
                  operationId: listOrders
                  responses:
                    '200': {description: OK}
            """;

    private static final String NO_OPERATIONS = """
            openapi: 3.1.0
            info: {title: Empty API, version: 1.0.0}
            paths: {}
            """;

    @TempDir
    Path directory;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    @Test
    void printsEachRuleOnceWithItsFixAndThePlacesThatNeedIt() throws IOException {
        int status = run(write(UNSECURED_ORDERS));

        assertThat(status).isEqualTo(BrekquaterApiCli.PASSED);
        assertThat(printed()).startsWith("API assessment: ")
                .contains("BQ-SEC-001", "  fix: ", "  doc: ", "  - GET /orders (listOrders)");
    }

    @Test
    void failsWhenAFindingIsAsSeriousAsTheFailOnSeverity() throws IOException {
        int status = run(write(UNSECURED_ORDERS), "--fail-on", "blocker");

        assertThat(status).isEqualTo(BrekquaterApiCli.FAILED);
        assertThat(errors()).contains("Findings of severity BLOCKER or worse: 1 (BQ-SEC-001 x1).");
    }

    @Test
    void passesWhenFailOnIsNone() throws IOException {
        assertThat(run(write(UNSECURED_ORDERS), "--fail-on", "NONE")).isEqualTo(BrekquaterApiCli.PASSED);
    }

    @Test
    void failsADocumentWithNoOperationsBecauseNothingWasChecked() throws IOException {
        int status = run(write(NO_OPERATIONS), "--fail-on", "MINOR");

        assertThat(status).isEqualTo(BrekquaterApiCli.FAILED);
        assertThat(errors()).contains("The check is incomplete, so it cannot pass: the OpenAPI document has no operations.");
    }

    @Test
    void checksNothingWhenTheFileIsNotThere() {
        int status = run(directory.resolve("missing.yaml").toString());

        assertThat(status).isEqualTo(BrekquaterApiCli.NOT_CHECKED);
        assertThat(errors()).contains("There is no OpenAPI document at ");
    }

    @Test
    void checksNothingWhenTheFileIsNotOpenApi() throws IOException {
        Path notOpenApi = Files.writeString(directory.resolve("notes.yaml"), "[unclosed");

        assertThat(run(notOpenApi.toString())).isEqualTo(BrekquaterApiCli.NOT_CHECKED);
        assertThat(errors()).contains("could not be read.");
    }

    @Test
    void explainsTheUsageWhenAnArgumentIsWrong() throws IOException {
        int status = run(write(UNSECURED_ORDERS), "--fail-on", "SOMETIMES");

        assertThat(status).isEqualTo(BrekquaterApiCli.NOT_CHECKED);
        assertThat(errors()).contains("--fail-on takes NONE, BLOCKER, MAJOR or MINOR, not SOMETIMES.", "Usage: ");
    }

    @Test
    void explainsTheUsageWhenNoFileIsGiven() {
        assertThat(run()).isEqualTo(BrekquaterApiCli.NOT_CHECKED);
        assertThat(errors()).contains("Usage: ");
    }

    private int run(String... arguments) {
        return BrekquaterApiCli.run(List.of(arguments), stream(out), stream(err));
    }

    private String write(String document) throws IOException {
        return Files.writeString(directory.resolve("openapi.yaml"), document).toString();
    }

    private String printed() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private String errors() {
        return err.toString(StandardCharsets.UTF_8);
    }

    private static PrintStream stream(ByteArrayOutputStream bytes) {
        return new PrintStream(bytes, true, StandardCharsets.UTF_8);
    }
}
