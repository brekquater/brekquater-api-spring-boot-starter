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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AcceptedFindingsTest {

    @TempDir
    Path project;

    private static Finding finding(RuleInput source, String location, String message) {
        return new Finding("BQ-TST-901", Severity.MAJOR, Category.SECURITY, message,
                new Evidence(source, location), "Fix it.", "https://x");
    }

    @Test
    void recognisesADocumentFindingByRuleAndPlaceWhateverItsMessageSays() {
        AcceptedFindings accepted =
                AcceptedFindings.of(List.of(finding(RuleInput.OPENAPI, "/paths/~1orders/get", "Old wording.")));

        assertThat(accepted.covers(finding(RuleInput.OPENAPI, "/paths/~1orders/get", "New wording."))).isTrue();
        assertThat(accepted.covers(finding(RuleInput.OPENAPI, "/paths/~1orders/post", "Old wording."))).isFalse();
    }

    @Test
    void doesNotAcceptAnotherVulnerabilityOfAnAcceptedPackage() {
        AcceptedFindings accepted = AcceptedFindings.of(
                List.of(finding(RuleInput.VULNERABILITIES, "pkg:maven/a/b@1", "It has CVE-1.")));

        assertThat(accepted.covers(finding(RuleInput.VULNERABILITIES, "pkg:maven/a/b@1", "It has CVE-2."))).isFalse();
    }

    @Test
    void doesNotAcceptAnotherBreakingChangeToAnAcceptedOperation() {
        AcceptedFindings accepted = AcceptedFindings.of(
                List.of(finding(RuleInput.BASELINE, "/paths/~1orders/get", "size became required.")));

        assertThat(accepted.covers(finding(RuleInput.BASELINE, "/paths/~1orders/get", "page became required.")))
                .isFalse();
    }

    @Test
    void writesASortedFileWithoutRepeatsThatReadsBackTheSame() throws IOException {
        List<Finding> findings = List.of(
                finding(RuleInput.OPENAPI, "/b", "B."),
                finding(RuleInput.BASELINE, "/a", "A changed."),
                finding(RuleInput.OPENAPI, "/b", "B again."));
        Path file = project.resolve("brekquater-accepted.json");

        AcceptedFindings.of(findings).write(file);

        assertThat(Files.readString(file)).doesNotContain("\r").endsWith("}\n")
                .containsSubsequence("\"/a\"", "\"A changed.\"", "\"/b\"")
                .doesNotContain("B again.", "\"B.\"");
        assertThat(AcceptedFindings.read(file).size()).isEqualTo(2);
        assertThat(AcceptedFindings.read(file).unmatchedBy(findings)).isZero();
    }

    @Test
    void countsTheEntriesThatMatchNoFinding() {
        AcceptedFindings accepted = AcceptedFindings.of(List.of(finding(RuleInput.OPENAPI, "/gone", "Gone.")));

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
