// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.SkippedRule;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AcceptedFindingsTest {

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

        assertThat(AcceptedFindings.read(file).size()).isZero();
    }

    @Test
    void createsTheDirectoriesTheFileGoesInto() throws IOException {
        Path file = project.resolve(Path.of("api", "quality", "accepted.json"));

        AcceptedFindings.of(List.of()).write(file);

        assertThat(file).exists();
    }

    @Test
    void suggestsRemovingUnmatchedEntriesOnlyWhenEveryRuleRan() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(key(RuleInput.OPENAPI, "/gone", "Gone.")));
        SkippedRule skipped = new SkippedRule("BQ-VUL-001", Category.SECURITY, RuleInput.VULNERABILITIES);

        assertThat(ConsoleSummary.accepted(accepted, List.of(), List.of()).orElseThrow())
                .endsWith("The accept goal removes them.");
        assertThat(ConsoleSummary.accepted(accepted, List.of(), List.of(skipped)).orElseThrow())
                .contains("rules that did not run")
                .doesNotContain("The accept goal removes them.");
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
        assertThat(AcceptedFindings.read(file).size()).isEqualTo(2);
        assertThat(AcceptedFindings.read(file).unmatchedBy(keys)).isZero();
    }

    @Test
    void countsTheEntriesThatMatchNoFinding() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(key(RuleInput.OPENAPI, "/gone", "Gone.")));

        assertThat(accepted.unmatchedBy(List.of())).isEqualTo(1);
    }

    @Test
    void acceptsNothingWhenThereIsNoFile() throws IOException {
        assertThat(AcceptedFindings.read(project.resolve("none.json")).size()).isZero();
    }

    @Test
    void refusesAFileThatIsNotAListOfAcceptedFindings() throws IOException {
        Path file = project.resolve("brekquater-accepted.json");

        Files.writeString(file, "{ not json");
        assertThatThrownBy(() -> AcceptedFindings.read(file)).hasMessage("It is not valid JSON.");
        Files.writeString(file, "[]");
        assertThatThrownBy(() -> AcceptedFindings.read(file)).hasMessageContaining("schemaVersion");
        Files.writeString(file, "{\"schemaVersion\": 1, \"findings\": [{\"ruleId\": \"BQ-DOC-001\"}]}");
        assertThatThrownBy(() -> AcceptedFindings.read(file)).hasMessageContaining("location");
    }
}
