// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.SourcePlace;
import com.brekquater.api.rules.StaticAnalysis;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The tool fixtures are cut down from what PMD 7.17.0 (maven-pmd-plugin 3.28.0), SpotBugs 4.10.5
 * (spotbugs-maven-plugin 4.10.5.0) and Checkstyle 10.26.1 and 9.3 (maven-checkstyle-plugin 3.6.0) wrote for a small
 * sample class. Descriptions are left out and machine paths replaced.
 */
class SarifLogTest {

    private static final Path PROJECT = Path.of("sample").toAbsolutePath();
    private static final String SOURCE = "src/main/java/sample/Orders.java";

    private static final String PMD = """
            {"version": "2.1.0", "runs": [{
              "tool": {"driver": {"name": "PMD", "version": "7.17.0", "rules": [
                {"id": "EmptyCatchBlock", "shortDescription": {"text": "Avoid empty catch blocks"},
                 "helpUri": "https://docs.pmd-code.org/rule#emptycatchblock",
                 "defaultConfiguration": {"level": "warning"}}]}},
              "results": [
                {"ruleId": "EmptyCatchBlock", "ruleIndex": 0, "message": {"text": "Avoid empty catch blocks"},
                 "level": "warning", "locations": [{"physicalLocation": {
                   "artifactLocation": {"uri": "PROJECT_URI/src/main/java/sample/Orders.java"},
                   "region": {"startLine": 16, "startColumn": 11, "endLine": 17, "endColumn": 10}}}]}],
              "invocations": [{"executionSuccessful": true, "toolConfigurationNotifications": [],
                               "toolExecutionNotifications": []}]}]}
            """;

    private static final String SPOTBUGS = """
            {"version": "2.1.0", "runs": [{
              "tool": {"driver": {"name": "SpotBugs", "version": "4.10.5", "rules": [
                {"id": "NP_ALWAYS_NULL", "shortDescription": {"text": "Null pointer dereference."},
                 "messageStrings": {"default": {"text": "Null pointer dereference of {0} in {1}."}},
                 "helpUri": "https://spotbugs.readthedocs.io/en/latest/bugDescriptions.html#NP_ALWAYS_NULL"},
                {"id": "UUF_UNUSED_FIELD", "shortDescription": {"text": "Unused field."}}]}},
              "invocations": [{"exitCode": 1, "exitCodeDescription": "BUGS FOUND", "executionSuccessful": true}],
              "originalUriBaseIds": {},
              "results": [
                {"ruleId": "UUF_UNUSED_FIELD", "ruleIndex": 1,
                 "message": {"id": "default", "text": "Unused field", "arguments": ["sample.Orders.unused"]},
                 "level": "note",
                 "locations": [{"physicalLocation": {"artifactLocation": {"uri": "sample/Orders.java"}}}]},
                {"ruleId": "NP_ALWAYS_NULL", "ruleIndex": 0,
                 "message": {"id": "default", "text": "Null pointer dereference",
                             "arguments": ["found", "sample.Orders.size(String)"]},
                 "level": "error",
                 "locations": [{"physicalLocation": {"artifactLocation": {"uri": "sample/Orders.java"},
                                                     "region": {"startLine": 12}}}]}]}]}
            """;

    // SpotBugs with Find Security Bugs 1.14.0 and PMD's security ruleset. SpotBugs links CWE to ordinary bugs too.
    private static final String SECURITY_TOOLS = """
            {"version": "2.1.0", "runs": [
              {"tool": {"driver": {"name": "SpotBugs", "version": "4.10.5", "rules": [
                {"id": "DM_DEFAULT_ENCODING", "properties": {"tags": ["I18N"]},
                 "relationships": [{"target": {"id": "173", "toolComponent": {"name": "CWE"}}, "kinds": ["superset"]}]},
                {"id": "SQL_INJECTION_JDBC", "properties": {"tags": ["SECURITY"]},
                 "relationships": [{"target": {"id": "89", "toolComponent": {"name": "CWE"}}, "kinds": ["superset"]}]}]}},
               "results": [
                {"ruleId": "DM_DEFAULT_ENCODING", "ruleIndex": 0, "level": "note",
                 "message": {"text": "Reliance on default encoding"}},
                {"ruleId": "SQL_INJECTION_JDBC", "ruleIndex": 1, "level": "warning",
                 "message": {"text": "Potential JDBC Injection"}}]},
              {"tool": {"driver": {"name": "PMD", "version": "7.17.0", "rules": [
                {"id": "HardCodedCryptoKey", "properties": {"ruleset": "Security", "priority": 3, "tags": ["Security"]}}]}},
               "results": [
                {"ruleId": "HardCodedCryptoKey", "ruleIndex": 0, "level": "warning",
                 "message": {"text": "Do not use hard coded encryption keys"}}]}]}
            """;

    private static final String CHECKSTYLE = """
            {"version": "2.1.0", "runs": [{
              "tool": {"driver": {"name": "Checkstyle", "version": "10.26.1", "rules": []}},
              "results": [
                {"level": "note", "ruleId": "import.unused", "message": {"text": "Unused import - java.util.List."},
                 "locations": [{"physicalLocation": {
                   "artifactLocation": {"uri": "PROJECT_SINGLE_SLASH_URI/src/main/java/sample/Orders.java"},
                   "region": {"startColumn": 8, "startLine": 3}}}]},
                {"level": "error", "ruleId": "catch.block.empty", "message": {"text": "Empty catch block."},
                 "locations": [{"physicalLocation": {
                   "artifactLocation": {"uri": "PROJECT_SINGLE_SLASH_URI/src/main/java/sample/Orders.java"},
                   "region": {"startColumn": 31, "startLine": 16}}}]}]}]}
            """;

    // Checkstyle 9.3, the version maven-checkstyle-plugin 3.6.0 brings, does not escape Windows paths.
    private static final String UNESCAPED_WINDOWS_PATH = """
            {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Checkstyle"}}, "results": [
              {"level": "note", "locations": [{"physicalLocation": {"artifactLocation": {
                "uri": "C:\\Users\\dev\\sample\\Orders.java"}}}]}]}]}
            """;

    @Test
    void readsASecurityTagInAnyCaseAndAScoreWrittenAsTextOrNumber() {
        StaticAnalysis analysis = read(securityLog("""
                {"id": "A", "properties": {"tags": ["SECURITY"]}},
                {"id": "B", "properties": {"security-severity": "9.8"}},
                {"id": "C", "properties": {"security-severity": 4}}"""));

        assertThat(analysis.issues())
                .extracting(AnalysisIssue::toolRule, AnalysisIssue::security, AnalysisIssue::securityScore)
                .containsExactly(
                        tuple("A", true, Optional.empty()),
                        tuple("B", true, Optional.of(9.8)),
                        tuple("C", true, Optional.of(4.0)));
    }

    @Test
    void ignoresAScoreOutsideTheRangeAndAWeaknessLinkWithoutATag() {
        StaticAnalysis analysis = read(securityLog("""
                {"id": "A", "properties": {"security-severity": "0.0"}},
                {"id": "B", "properties": {"security-severity": "high"}},
                {"id": "C", "relationships": [{"target": {"id": "89", "toolComponent": {"name": "CWE"}}}]}"""));

        assertThat(analysis.issues()).extracting(AnalysisIssue::security).containsExactly(false, false, false);
    }

    private static String securityLog(String rules) {
        return """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Lint", "rules": [%s]}},
                  "results": [{"ruleId": "A", "message": {"text": "a"}}, {"ruleId": "B", "message": {"text": "b"}},
                              {"ruleId": "C", "message": {"text": "c"}}]}]}""".formatted(rules);
    }

    @Test
    void tellsTheSecurityResultsOfRealToolsFromTheOtherBugs() {
        assertThat(read(SECURITY_TOOLS).issues())
                .extracting(AnalysisIssue::toolRule, AnalysisIssue::security)
                .containsExactlyInAnyOrder(tuple("DM_DEFAULT_ENCODING", false), tuple("SQL_INJECTION_JDBC", true),
                        tuple("HardCodedCryptoKey", true));
    }

    @Test
    void readsWhatPmdFound() {
        assertThat(read(PMD).issues()).containsExactly(new AnalysisIssue(
                AnalysisLevel.WARNING, "PMD", "EmptyCatchBlock", "Avoid empty catch blocks",
                new SourcePlace(SOURCE, 16), Optional.of("https://docs.pmd-code.org/rule#emptycatchblock")));
    }

    @Test
    void readsWhatSpotBugsFoundMostSeriousFirst() {
        assertThat(read(SPOTBUGS).issues())
                .extracting(AnalysisIssue::level, AnalysisIssue::toolRule, AnalysisIssue::source)
                .containsExactly(
                        tuple(AnalysisLevel.ERROR, "NP_ALWAYS_NULL", new SourcePlace("sample/Orders.java", 12)),
                        tuple(AnalysisLevel.NOTE, "UUF_UNUSED_FIELD", new SourcePlace("sample/Orders.java", 0)));
    }

    @Test
    void readsWhatCheckstyleFound() {
        assertThat(read(CHECKSTYLE).issues())
                .extracting(AnalysisIssue::level, AnalysisIssue::toolRule, AnalysisIssue::source)
                .containsExactly(
                        tuple(AnalysisLevel.ERROR, "catch.block.empty", new SourcePlace(SOURCE, 16)),
                        tuple(AnalysisLevel.NOTE, "import.unused", new SourcePlace(SOURCE, 3)));
    }

    @Test
    void refusesTheUnescapedPathsOfOldCheckstyleOnWindows() {
        assertThatExceptionOfType(UnreadableReportException.class)
                .isThrownBy(() -> read(UNESCAPED_WINDOWS_PATH))
                .withMessage("The file is not well-formed JSON.");
    }

    @ParameterizedTest
    @CsvSource({
        "../../../home/alice/secret/A.java, A.java",
        "src/../../A.java, A.java",
        "PROJECT_URI/../../home/alice/A.java, A.java",
        "%2E%2E/alice/A.java, A.java",
        "./src/../A.java, ./src/../A.java",
        "PROJECT_URI/src/A%20b+c.java, src/A b+c.java",
        "file:///elsewhere/secret/home/A.java, A.java",
        "/home/dev/other/A.java, A.java",
        "C:/Users/dev/other/A.java, A.java",
        "C:\\\\Users\\\\dev\\\\other\\\\A.java, A.java",
        "src\\\\main\\\\A.java, src/main/A.java"
    })
    void showsNoAbsolutePaths(String address, String shown) {
        StaticAnalysis analysis = read(withResult(
                "{\"locations\": [{\"physicalLocation\": {\"artifactLocation\": {\"uri\": \"" + address + "\"}}}]}"));

        assertThat(analysis.issues()).extracting(issue -> issue.source().path()).containsExactly(shown);
    }

    @Test
    void resolvesAnAddressAgainstItsBase() {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool"}},
                  "originalUriBaseIds": {"SRC": {"uri": "PROJECT_URI/src/main/java/"}},
                  "results": [{"locations": [{"physicalLocation": {
                    "artifactLocation": {"uri": "sample/Orders.java", "uriBaseId": "SRC"}}}]}]}]}
                """;

        assertThat(read(log).issues()).extracting(issue -> issue.source().path()).containsExactly(SOURCE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            "SRC": {"uri": "src/main/java/"}                                                             | src/main/java/
            "SRC": {"uri": "src/main/java", "uriBaseId": "ROOT"}, "ROOT": {"uri": "PROJECT_URI/"}        | src/main/java/
            "SRC": {"uri": "java/", "uriBaseId": "MAIN"}, "MAIN": {"uri": "src/main/"}                   | src/main/java/
            "SRC": {"uri": "a/", "uriBaseId": "B"}, "B": {"uri": "b/", "uriBaseId": "SRC"}               | b/a/b/a/b/a/b/a/b/a/
            "SRC": {"description": {"text": "Not said"}}                                                 | ''
            """)
    void keepsWhatRelativeAndChainedBasesAdd(String bases, String prefix) {
        String log = """
                {"version": "2.1.0", "runs": [{"originalUriBaseIds": {%s},
                  "results": [{"locations": [{"physicalLocation": {
                    "artifactLocation": {"uri": "Orders.java", "uriBaseId": "SRC"}}}]}]}]}
                """.formatted(bases);

        assertThat(read(log).issues()).extracting(issue -> issue.source().path()).containsExactly(prefix + "Orders.java");
    }

    @Test
    void keepsWholePathsWhenTheProjectIsTheRootOfTheFileSystem() {
        Path root = PROJECT.getRoot();
        String log = withResult("{\"locations\": [{\"physicalLocation\": {\"artifactLocation\": {\"uri\": \""
                + root.toUri() + "app/src/A.java\"}}}]}");

        StaticAnalysis analysis = SarifLog.read(stream(log), root).orElseThrow();

        assertThat(analysis.issues()).extracting(issue -> issue.source().path()).containsExactly("app/src/A.java");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"ruleId": "R"}                                   | ERROR
            {"ruleIndex": 0}                                  | ERROR
            {"rule": {"id": "R"}}                             | ERROR
            {"ruleId": "R", "level": "note"}                  | NOTE
            {"ruleId": "other"}                               | WARNING
            """)
    void takesTheLevelFromTheResultThenFromTheRuleThenWarns(String result, AnalysisLevel level) {
        assertThat(read(withResult(result)).issues()).extracting(AnalysisIssue::level).containsExactly(level);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"level": "none"}
            {"kind": "pass"}
            {"baselineState": "absent"}
            {"suppressions": [{"kind": "inSource"}]}
            {"suppressions": [{"kind": "external", "status": "accepted"}]}
            """)
    void leavesOutWhatIsNoOpenProblem(String result) {
        assertThat(read(withResult(result)).issues()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"suppressions": []}
            {"suppressions": [{"kind": "external", "status": "underReview"}]}
            {"suppressions": [{"kind": "external", "status": "rejected"}]}
            {"baselineState": "unchanged"}
            """)
    void keepsWhatIsStillOpen(String result) {
        assertThat(read(withResult(result)).issues()).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"rule": {"index": 0}}
            {"ruleId": "R/variant", "ruleIndex": 0}
            {"ruleId": "R", "ruleIndex": 7}
            """)
    void findsTheRuleByPositionOrByIdAndKeepsItsLevel(String result) {
        assertThat(read(withResult(result)).issues()).extracting(AnalysisIssue::level)
                .containsExactly(AnalysisLevel.ERROR);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"ruleId": "java/x", "rule": {"index": 0, "toolComponent": {"index": 0}}}
            {"rule": {"index": 0, "toolComponent": {"index": 0}}}
            {"ruleId": "java/x"}
            {"ruleId": "java/x", "ruleIndex": 0, "rule": {"toolComponent": {"name": "queries"}}}
            """)
    void findsARuleThatAnExtensionOfTheToolDescribes(String result) {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {
                  "driver": {"name": "Tool", "rules": [{"id": "other", "defaultConfiguration": {"level": "note"}}]},
                  "extensions": [{"name": "queries", "rules": [{"id": "java/x", "helpUri": "https://example.com/x",
                    "defaultConfiguration": {"level": "error"}}]}]},
                  "results": [%s]}]}
                """.formatted(result);

        assertThat(read(log).issues())
                .extracting(AnalysisIssue::level, AnalysisIssue::toolRule, AnalysisIssue::helpUrl)
                .containsExactly(tuple(AnalysisLevel.ERROR, "java/x", Optional.of("https://example.com/x")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"id": "found", "arguments": ["x", "$1"]}     | Found x in $1, {braces} and {2}.
            {"id": "other"}                               | A rule.
            {"text": "Said {0}", "id": "found"}           | Said {0}
            """)
    void putsAMessageTogetherFromTheTextItsRuleKeeps(String message, String said) {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool", "rules": [
                  {"id": "R", "shortDescription": {"text": "A rule."},
                   "messageStrings": {"found": {"text": "Found {0} in {1}, {{braces}} and {2}."}}}]}},
                  "results": [{"ruleId": "R", "message": %s}]}]}
                """.formatted(message);

        assertThat(read(log).issues()).extracting(AnalysisIssue::message).containsExactly(said);
    }

    @Test
    void neverCutsACharacterInHalf() {
        String emoji = Character.toString(0x1F600);
        String log = withResult("{\"message\": {\"text\": \"" + "a".repeat(499) + emoji + " tail\"}}");

        assertThat(read(log).issues()).extracting(AnalysisIssue::message).containsExactly("a".repeat(499) + "…");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"version": "2.1.0", "runs": []}
            {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool"}}}]}
            {"version": "2.1.0", "runs": [{"results": null}]}
            {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Brekquater API"}}, "results": []}]}
            """)
    void saysThatALogHoldsNoScan(String log) {
        assertThat(SarifLog.read(stream(log), PROJECT)).isEmpty();
    }

    @Test
    void readsAScanThatFoundNothingAsAScan() {
        assertThat(SarifLog.read(stream(withResult("")), PROJECT)).contains(StaticAnalysis.none());
    }

    @Test
    void cutsALongMessageAndKeepsOnlyWebLinks() {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool", "rules": [
                  {"id": "R", "helpUri": "file:///home/dev/rules.html"}]}},
                  "results": [{"ruleId": "R", "message": {"text": "%s"}}]}]}
                """.formatted("a".repeat(600));

        AnalysisIssue issue = read(log).issues().get(0);

        assertThat(issue.message()).hasSize(501).endsWith("…");
        assertThat(issue.helpUrl()).isEmpty();
    }

    @Test
    void keepsAProblemThatIsReportedTwiceTwice() {
        String log = withResult("{\"ruleId\": \"R\"}, {\"ruleId\": \"R\"}");

        assertThat(read(log).issues()).hasSize(2);
    }

    @Test
    void doesNotReadBackTheFindingsOfThisLibrary() {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Brekquater API"}},
                  "results": [{"ruleId": "BQ-DOC-001"}]},
                 {"tool": {"driver": {"name": "Tool"}}, "results": []}]}
                """;

        assertThat(read(log).issues()).isEmpty();
    }

    @Test
    void refusesAToolThatFailedAndReportsNothing() {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool"}},
                  "invocations": [{"executionSuccessful": false}], "results": []}]}
                """;

        assertThatExceptionOfType(UnreadableReportException.class).isThrownBy(() -> read(log));
    }

    @Test
    void keepsWhatAToolReportedBeforeItFailed() {
        String log = """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool"}},
                  "invocations": [{"executionSuccessful": false}], "results": [{"ruleId": "R"}]}]}
                """;

        assertThat(read(log).issues()).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            ''
            []
            {"runs": []}
            {"version": "2.0.0", "runs": []}
            {"version": "2.1.0"}
            <BugCollection/>
            """)
    void refusesAFileThatIsNotASarifLog(String content) {
        assertThatExceptionOfType(UnreadableReportException.class).isThrownBy(() -> read(content));
    }

    @Test
    void addsUpTheReportsOfSeveralTools() {
        List<AnalysisIssue> issues = read(PMD).plus(read(SPOTBUGS)).issues();

        assertThat(issues).extracting(AnalysisIssue::tool).containsExactly("SpotBugs", "PMD", "SpotBugs");
        assertThat(StaticAnalysis.none().issues()).isEmpty();
    }

    @Test
    void findsAFileThatAResultNamesOnlyByItsPositionAmongTheArtifacts() {
        String log = """
                {"version": "2.1.0", "runs": [{"artifacts": [{"location": {"uri": "src/Orders.java"}}],
                  "results": [{"locations": [{"physicalLocation": {"artifactLocation": {"index": 0},
                                                                  "region": {"startLine": 7}}}]}]}]}
                """;

        assertThat(read(log).issues()).extracting(AnalysisIssue::source)
                .containsExactly(new SourcePlace("src/Orders.java", 7));
    }

    @Test
    void namesNoFileForAPositionThatIsNotAmongTheArtifacts() {
        String log = withResult("""
                {"locations": [{"physicalLocation": {"artifactLocation": {"index": 3}}}]}""");

        assertThat(read(log).issues()).extracting(issue -> issue.source().path()).containsExactly("");
    }

    private static String withResult(String results) {
        return """
                {"version": "2.1.0", "runs": [{"tool": {"driver": {"name": "Tool", "rules": [
                  {"id": "R", "defaultConfiguration": {"level": "error"}}]}},
                  "results": [%s]}]}
                """.formatted(results);
    }

    private static StaticAnalysis read(String log) {
        return SarifLog.read(stream(log), PROJECT).orElseThrow();
    }

    private static InputStream stream(String log) {
        String uri = PROJECT.toUri().toString().replaceAll("/$", "");
        String filled = log.replace("PROJECT_URI", uri)
                .replace("PROJECT_SINGLE_SLASH_URI", uri.replace("file:///", "file:/"));
        return new ByteArrayInputStream(filled.getBytes(StandardCharsets.UTF_8));
    }
}
