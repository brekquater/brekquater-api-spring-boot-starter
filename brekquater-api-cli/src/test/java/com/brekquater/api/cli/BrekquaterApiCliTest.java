// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.Severity;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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

        assertThat(status).isEqualTo(Check.PASSED);
        assertThat(printed()).startsWith("API assessment: ")
                .contains("BQ-SEC-001", "  fix: ", "  doc: ", "  - GET /orders (listOrders)");
    }

    @Test
    void failsWhenAFindingIsAsSeriousAsTheFailOnSeverity() throws IOException {
        int status = run(write(UNSECURED_ORDERS), "--fail-on", "blocker");

        assertThat(status).isEqualTo(Check.FAILED);
        assertThat(errors()).contains("Findings of severity BLOCKER or worse: 1 (BQ-SEC-001 x1).");
    }

    @Test
    void passesWhenFailOnIsNone() throws IOException {
        assertThat(run(write(UNSECURED_ORDERS), "--fail-on", "NONE")).isEqualTo(Check.PASSED);
    }

    @Test
    void failsADocumentWithNoOperationsBecauseNothingWasChecked() throws IOException {
        int status = run(write(NO_OPERATIONS), "--fail-on", "MINOR");

        assertThat(status).isEqualTo(Check.FAILED);
        assertThat(errors()).contains("The check is incomplete, so it cannot pass: the OpenAPI document has no operations.");
    }

    @Test
    void passesWhenNoFindingIsAsSeriousAsTheFailOnSeverity() throws IOException {
        int status = check(write(UNSECURED_ORDERS), new RuleRegistry(List.of()));

        assertThat(status).isEqualTo(Check.PASSED);
        assertThat(errors()).isEmpty();
    }

    @Test
    void failsWhenARuleFailsToRunBecauseItsFindingsAreMissing() throws IOException {
        int status = check(write(UNSECURED_ORDERS), new RuleRegistry(List.of(new ThrowingRule("BQ-TST-001"))));

        assertThat(status).isEqualTo(Check.FAILED);
        assertThat(errors()).contains("BQ-TST-001 failed with ", " and was left out.",
                "The check is incomplete, so it cannot pass: some rules failed to run.");
    }

    @Test
    void exitsWithTheStatusOfTheCheckAndPrintsNothingButTheCheck() throws IOException, InterruptedException {
        Process process = new ProcessBuilder(javaRunningTheCli(write(UNSECURED_ORDERS), "--fail-on", "BLOCKER"))
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(process.waitFor()).isEqualTo(Check.FAILED);
        assertThat(output).startsWith("API assessment: ").doesNotContain("SLF4J");
    }

    @Test
    void checksNothingWhenTheFileIsNotThere() {
        int status = run(directory.resolve("missing.yaml").toString());

        assertThat(status).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("There is no OpenAPI document at ");
    }

    @Test
    void checksNothingWhenTheFileIsNotOpenApi() throws IOException {
        Path notOpenApi = Files.writeString(directory.resolve("notes.yaml"), "[unclosed");

        assertThat(run(notOpenApi.toString())).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("could not be read.");
    }

    @Test
    void explainsTheUsageWhenAnArgumentIsWrong() throws IOException {
        int status = run(write(UNSECURED_ORDERS), "--fail-on", "SOMETIMES");

        assertThat(status).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("--fail-on takes NONE, BLOCKER, MAJOR or MINOR, not SOMETIMES.", "Usage: ");
    }

    @Test
    void explainsTheUsageWhenNoFileIsGiven() {
        assertThat(run()).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("Usage: ");
    }

    @Test
    void explainsTheUsageWhenAnOptionTakesThePlaceOfTheFile() {
        assertThat(run("--help")).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("Usage: ");
    }

    @Test
    void explainsTheUsageForAnUnknownOption() {
        assertThat(run("openapi.yaml", "--format", "json")).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("Usage: ");
    }

    private int run(String... arguments) {
        return Check.run(List.of(arguments), stream(out), stream(err));
    }

    private int check(String document, RuleRegistry rules) {
        Arguments arguments = new Arguments(Path.of(document), Optional.of(Severity.BLOCKER));
        return new Check(arguments, stream(out), stream(err)).run(rules);
    }

    // Passes on this JVM's agents, so JaCoCo measures main in the child as well.
    private static List<String> javaRunningTheCli(String... arguments) {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(argument -> argument.startsWith("-javaagent:"))
                .forEach(command::add);
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), BrekquaterApiCli.class.getName()));
        command.addAll(List.of(arguments));
        return command;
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
