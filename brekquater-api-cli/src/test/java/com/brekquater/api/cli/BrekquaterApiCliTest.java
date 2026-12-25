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
import java.util.Set;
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
    void passesADocumentWithNoOperationsWithAWarning() throws IOException {
        int status = run(write(NO_OPERATIONS), "--fail-on", "BLOCKER");

        assertThat(status).isEqualTo(Check.PASSED);
        assertThat(errors()).contains("Warning: the OpenAPI document has no operations, so no operation was checked.")
                .doesNotContain("incomplete");
    }

    @Test
    void stillFailsADocumentWithNoOperationsWhenARuleFailsToRun() throws IOException {
        int status = check(write(NO_OPERATIONS), new RuleRegistry(List.of(new ThrowingRule("BQ-TST-001"))));

        assertThat(status).isEqualTo(Check.FAILED);
        assertThat(errors()).contains("The check is incomplete, so it cannot pass: some rules failed to run.");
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
    void leavesOutADisabledRule() throws IOException {
        int status = run(write(UNSECURED_ORDERS), "--disable", "BQ-SEC-001", "--fail-on", "BLOCKER");

        assertThat(status).isEqualTo(Check.PASSED);
        assertThat(printed()).doesNotContain("BQ-SEC-001");
    }

    @Test
    void checksNothingWhenADisabledRuleDoesNotExist() throws IOException {
        int status = run(write(UNSECURED_ORDERS), "--disable", "BQ-SEC-999");

        assertThat(status).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("No rule has the ID BQ-SEC-999.");
    }

    @Test
    void passesOnFindingsThatWereAcceptedAndMarksThem() throws IOException {
        String document = write(UNSECURED_ORDERS);
        String accepted = directory.resolve("accepted.json").toString();
        assertThat(run(document, "--accepted", accepted, "--accept")).isEqualTo(Check.PASSED);
        assertThat(printed()).startsWith("Accepted findings: ").contains("commit it.");

        int status = run(document, "--accepted", accepted, "--fail-on", "MINOR");

        assertThat(status).isEqualTo(Check.PASSED);
        assertThat(printed()).contains("  - GET /orders (listOrders) (accepted)");
    }

    @Test
    void printsOnlyWhatIsNewAndCountsWhatIsGone() throws IOException {
        String accepted = directory.resolve("accepted.json").toString();
        run(write(UNSECURED_ORDERS), "--accepted", accepted, "--accept");
        out.reset();
        String changed = write(UNSECURED_ORDERS.replace("operationId: listOrders", "summary: List the orders"));

        run(changed, "--accepted", accepted, "--new-only");

        assertThat(printed()).contains("BQ-API-001").doesNotContain("BQ-SEC-001");
        assertThat(printed()).contains("Accepted entries that match nothing any more: 1.");
    }

    @Test
    void keepsTheAcceptedEntriesOfRulesThatDidNotRun() throws IOException {
        Path accepted = Files.writeString(directory.resolve("accepted.json"), """
                {"schemaVersion": 1, "findings": [{"ruleId": "BQ-TST-001", "location": "jacoco.xml"}]}
                """);

        run(write(UNSECURED_ORDERS), "--accepted", accepted.toString(), "--accept");

        assertThat(Files.readString(accepted)).contains("BQ-TST-001", "BQ-SEC-001");
    }

    @Test
    void acceptsNothingWhenTheCheckIsIncomplete() throws IOException {
        Path accepted = directory.resolve("accepted.json");

        int status = run(write(NO_OPERATIONS), "--accepted", accepted.toString(), "--accept");

        assertThat(status).isEqualTo(Check.FAILED);
        assertThat(errors()).contains("Nothing was written, because the check is incomplete: ");
        assertThat(accepted).doesNotExist();
    }

    @Test
    void checksNothingWhenTheAcceptedFileIsNotOne() throws IOException {
        Path accepted = Files.writeString(directory.resolve("accepted.json"), "[]");

        int status = run(write(UNSECURED_ORDERS), "--accepted", accepted.toString());

        assertThat(status).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("could not be read.");
    }

    @Test
    void saysSoWhenTheAcceptedFileCannotBeWritten() throws IOException {
        Path inAFile = Files.writeString(directory.resolve("notes.txt"), "x").resolve("accepted.json");

        int status = run(write(UNSECURED_ORDERS), "--accepted", inAFile.toString(), "--accept");

        assertThat(status).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("could not be written.");
    }

    @Test
    void explainsTheUsageWhenAnOptionHasNoValue() throws IOException {
        assertThat(run(write(UNSECURED_ORDERS), "--disable")).isEqualTo(Check.NOT_CHECKED);
        assertThat(errors()).contains("Unknown option, or an option without its value: --disable.", "Usage: ");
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
        assertThat(run("--fail-on", "MAJOR")).isEqualTo(Check.NOT_CHECKED);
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

    @Test
    void reportsTheOperationsOfOpenApi32ThatItDoesNotCheckAndCannotPass() throws IOException {
        String document = write("""
                openapi: 3.2.0
                info: {title: Orders API, version: "1.0.0"}
                paths:
                  /orders:
                    get: {responses: {'200': {description: OK}}}
                    query: {responses: {'200': {description: OK}}}
                    additionalOperations:
                      PURGE: {responses: {'204': {description: Gone}}}
                """);
        String accepted = directory.resolve("accepted.json").toString();

        assertThat(run(document, "--accepted", accepted, "--accept")).isEqualTo(Check.PASSED);
        assertThat(run(document, "--accepted", accepted, "--fail-on", "MINOR")).isEqualTo(Check.FAILED);
        assertThat(err.toString(StandardCharsets.UTF_8))
                .contains("Not checked: QUERY /orders, PURGE /orders.")
                .contains("some operations are not checked.");
    }

    @Test
    void printsTheUsageForHelpAndPasses() {
        assertThat(run("--help")).isEqualTo(Check.PASSED);
        assertThat(run("-h")).isEqualTo(Check.PASSED);
        assertThat(out.toString(StandardCharsets.UTF_8)).contains(Arguments.USAGE).contains("/api/cli");
    }

    @Test
    void printsItsVersion() {
        assertThat(run("--version")).isEqualTo(Check.PASSED);
        assertThat(out.toString(StandardCharsets.UTF_8)).startsWith("brekquater-api-cli ");
    }

    @Test
    void saysSoWhenTheDocumentIsADirectory() {
        assertThat(run(directory.toString())).isEqualTo(Check.NOT_CHECKED);
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("is a directory; give the OpenAPI file in it.");
    }

    private int check(String document, RuleRegistry rules) {
        Arguments arguments = new Arguments(
                Path.of(document),
                Optional.of(Severity.BLOCKER),
                Set.of(),
                new Arguments.Baseline(directory.resolve("none.json"), false, false));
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
