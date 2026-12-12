// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AcceptedFindingsTest {

    @Test
    void refusesADirectoryAndSaysSo(@TempDir Path directory) {
        assertThatThrownBy(() -> AcceptedFindings.read(directory, ruleId -> false))
                .isInstanceOf(IOException.class)
                .hasMessage("It is a directory, not a file.");
    }

    @Test
    void countsTheEntriesOfRulesThatDidNotRun() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(
                new FindingKey("BQ-ARC-002", "surefire-reports", "No test.", "", 0),
                new FindingKey("BQ-DOC-001", "/paths/~1a/get", "No summary.", "", 0)));

        assertThat(accepted.ofRulesThatDidNotRun("BQ-DOC-001"::equals)).isEqualTo(1);
    }

    @TempDir
    Path project;

    private static final ApiDocument DOCUMENT = document("http://old.example.com");

    private static ApiDocument document(String server) {
        String yaml = "openapi: 3.1.0\ninfo: {title: Orders API, version: 1.0.0}\nservers: [{url: '" + server
                + "'}]\npaths: {}\n";
        return ApiDocument.read(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    private static Finding finding(RuleInput source, String location, String message) {
        return new Finding("BQ-TST-901", Severity.MAJOR, Category.SECURITY, message,
                new Evidence(source, location), "Fix it.", "https://x");
    }

    private static AcceptedFindings read(Path file) throws IOException {
        return AcceptedFindings.read(file, "BQ-TST-901"::equals);
    }

    private static FindingKey key(RuleInput source, String location, String message) {
        return FindingKey.of(finding(source, location, message), DOCUMENT);
    }

    @Test
    void doesNotAcceptAFindingWhoseMessageNowNamesSomethingElse() {
        AcceptedFindings accepted =
                AcceptedFindings.of(List.of(key(RuleInput.OPENAPI, "/paths/~1orders/get", "In the URL: token.")));

        assertThat(accepted.covers(key(RuleInput.OPENAPI, "/paths/~1orders/get", "In the URL: token."))).isTrue();
        assertThat(accepted.covers(key(RuleInput.OPENAPI, "/paths/~1orders/get", "In the URL: token, password.")))
                .isFalse();
        assertThat(accepted.covers(key(RuleInput.OPENAPI, "/paths/~1orders/post", "In the URL: token."))).isFalse();
    }

    @Test
    void doesNotAcceptAnotherItemAtAnAcceptedListPosition() {
        Finding plainHttp = finding(RuleInput.OPENAPI, "/servers/0", "Server is reached over plain http.");
        AcceptedFindings accepted = AcceptedFindings.of(List.of(FindingKey.of(plainHttp, DOCUMENT)));

        assertThat(accepted.covers(FindingKey.of(plainHttp, document("http://old.example.com")))).isTrue();
        assertThat(accepted.covers(FindingKey.of(plainHttp, document("http://new.example.org")))).isFalse();
        assertThat(FindingKey.of(plainHttp, DOCUMENT).item()).hasSize(16).doesNotContain("example");
    }

    @Test
    void acceptsCoverageWhateverThePercentageInItsMessage() {
        AcceptedFindings accepted =
                AcceptedFindings.of(List.of(key(RuleInput.COVERAGE, "jacoco.xml", "Line coverage is 70%.")));

        assertThat(accepted.covers(key(RuleInput.COVERAGE, "jacoco.xml", "Line coverage is 5%."))).isTrue();
    }

    @Test
    void readsAFileThatStartsWithAByteOrderMark() throws IOException {
        Path file = project.resolve("brekquater-accepted.json");
        Files.writeString(file, "\uFEFF{\"schemaVersion\": 1, \"findings\": []}");

        assertThat(read(file).size()).isZero();
    }

    private static Finding inCode(String location) {
        return finding(RuleInput.STATIC_ANALYSIS, location, "PMD EmptyCatchBlock: Avoid empty catch blocks");
    }

    private AcceptedFindings acceptedAndReadBack(Finding... findings) throws IOException {
        Path file = project.resolve("brekquater-accepted.json");
        FindingKeys keys = FindingKeys.of(List.of(findings), DOCUMENT);
        AcceptedFindings.of(Stream.of(findings).map(keys::of).toList()).write(file);
        return read(file);
    }

    private static List<Boolean> covered(AcceptedFindings accepted, Finding... findings) {
        FindingKeys keys = FindingKeys.of(List.of(findings), DOCUMENT);
        return Stream.of(findings).map(keys::of).map(accepted::covers).toList();
    }

    @Test
    void keepsAcceptingAProblemInTheCodeThatMovedToAnotherLine() throws IOException {
        AcceptedFindings accepted = acceptedAndReadBack(inCode("src/Orders.java:12"));

        assertThat(covered(accepted, inCode("src/Orders.java:40"))).containsExactly(true);
        assertThat(covered(accepted, inCode("src/Invoices.java:12"))).containsExactly(false);
    }

    @Test
    void acceptsAsManyEqualProblemsInAFileAsWereAccepted() throws IOException {
        AcceptedFindings accepted = acceptedAndReadBack(inCode("A.java:1"), inCode("A.java:2"));

        assertThat(accepted.size()).isEqualTo(2);
        assertThat(covered(accepted, inCode("A.java:5"), inCode("A.java:6"), inCode("A.java:7")))
                .containsExactly(true, true, false);
    }

    @Test
    void countsTwoProblemsOnOneLineAsTwo() throws IOException {
        AcceptedFindings accepted = acceptedAndReadBack(inCode("A.java:1"));

        assertThat(covered(accepted, inCode("A.java:1"), inCode("A.java:1"))).containsExactly(true, false);
    }

    @Test
    void readsBackAProblemWhoseToolNamedNoFile() throws IOException {
        AcceptedFindings accepted = acceptedAndReadBack(inCode(""));

        assertThat(covered(accepted, inCode(""))).containsExactly(true);
    }

    @Test
    void letsOneEntryCoverEveryEqualFindingAboutTheDocument() throws IOException {
        Finding twice = finding(RuleInput.OPENAPI, "/paths/~1orders/get", "Wrong.");
        AcceptedFindings accepted = acceptedAndReadBack(twice);

        assertThat(covered(accepted, twice, finding(RuleInput.OPENAPI, "/paths/~1orders/get", "Wrong.")))
                .containsExactly(true, true);
    }

    @Test
    void takesARepeatedEntryAsOneForARuleThatDoesNotCountThem() throws IOException {
        Path file = project.resolve("brekquater-accepted.json");
        String entry = "{\"ruleId\": \"BQ-DOC-001\", \"location\": \"/paths\"}";
        Files.writeString(file, "{\"schemaVersion\": 1, \"findings\": [" + entry + ", " + entry + "]}");

        assertThat(read(file).size()).isEqualTo(1);
    }

    @Test
    void createsTheDirectoriesTheFileGoesInto() throws IOException {
        Path file = project.resolve(Path.of("api", "quality", "accepted.json"));

        AcceptedFindings.of(List.of()).write(file);

        assertThat(file).exists();
    }

    @Test
    void writesASortedFileWithoutRepeatsThatReadsBackTheSame() throws IOException {
        List<FindingKey> keys = List.of(
                key(RuleInput.OPENAPI, "/b", "B."),
                key(RuleInput.BASELINE, "/a", "A changed."),
                key(RuleInput.OPENAPI, "/b", "B."));
        Path file = project.resolve("brekquater-accepted.json");

        AcceptedFindings.of(keys).write(file);

        assertThat(Files.readString(file)).doesNotContain("\r").endsWith("}\n")
                .containsSubsequence("\"/a\"", "\"A changed.\"", "\"/b\"", "\"B.\"");
        assertThat(read(file).size()).isEqualTo(2);
        assertThat(read(file).unmatchedBy(keys)).isZero();
    }

    @Test
    void countsTheEntriesThatMatchNoFinding() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(key(RuleInput.OPENAPI, "/gone", "Gone.")));

        assertThat(accepted.unmatchedBy(List.of())).isEqualTo(1);
    }

    @Test
    void acceptsNothingWhenThereIsNoFile() throws IOException {
        assertThat(read(project.resolve("none.json")).size()).isZero();
    }

    @Test
    void refusesAFileThatIsNotAListOfAcceptedFindings() throws IOException {
        Path file = project.resolve("brekquater-accepted.json");

        Files.writeString(file, "{ not json");
        assertThatThrownBy(() -> read(file)).hasMessage("It is not valid JSON.");
        Files.writeString(file, "[]");
        assertThatThrownBy(() -> read(file)).hasMessageContaining("schemaVersion");
        Files.writeString(file, "{\"schemaVersion\": 1, \"findings\": [{\"ruleId\": \"BQ-DOC-001\"}]}");
        assertThatThrownBy(() -> read(file)).hasMessageContaining("location");
        Files.writeString(file, "{\"schemaVersion\": 1, \"findings\": [{\"ruleId\": \"R\", \"location\": null}]}");
        assertThatThrownBy(() -> read(file)).hasMessageContaining("location");
    }

    @Test
    void keepsTheEntriesOfRulesThatDidNotRunWhenReplaced() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(
                new FindingKey("BQ-TST-901", "/gone", "Gone.", ""),
                new FindingKey("BQ-TST-902", "jacoco.xml", "", "")));
        FindingKey found = new FindingKey("BQ-TST-901", "/new", "New.", "");

        AcceptedFindings replaced = accepted.replacedBy(List.of(found), "BQ-TST-901"::equals);

        assertThat(replaced.size()).isEqualTo(2);
        assertThat(replaced.covers(found)).isTrue();
        assertThat(replaced.covers(new FindingKey("BQ-TST-902", "jacoco.xml", "", ""))).isTrue();
    }

    @Test
    void countsAsGoneOnlyEntriesOfRulesThatRan() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(
                new FindingKey("BQ-TST-901", "/gone", "Gone.", ""),
                new FindingKey("BQ-TST-902", "jacoco.xml", "", "")));

        assertThat(accepted.unmatchedBy(List.of())).isEqualTo(2);
        assertThat(accepted.unmatchedBy(List.of(), "BQ-TST-901"::equals)).isEqualTo(1);
    }
}
