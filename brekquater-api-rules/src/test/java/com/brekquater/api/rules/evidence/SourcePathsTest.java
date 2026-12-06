// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SourcePathsTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    @Test
    void makesAFileInsideTheProjectRelativeToIt() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());
        String inside = Path.of("project", "src", "Main.java").toAbsolutePath().toUri().toString();

        assertThat(paths.relative(json("{\"uri\": \"" + inside + "\"}"), json("{}"))).isEqualTo("src/Main.java");
    }

    @Test
    void keepsOnlyTheFileNameOfAFileElsewhere() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());

        assertThat(paths.relative(json("{\"uri\": \"file:///elsewhere/other/Thing.java\"}"), json("{}")))
                .isEqualTo("Thing.java");
    }

    @Test
    void keepsARelativeAddressThatStaysBelowItsStart() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());

        assertThat(paths.relative(json("{\"uri\": \"src/../docs/A.md\"}"), json("{}"))).isEqualTo("src/../docs/A.md");
    }

    @Test
    void dropsAPathThatClimbsAboveItsStart() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());

        assertThat(paths.relative(json("{\"uri\": \"../../secret/Key.java\"}"), json("{}"))).isEqualTo("Key.java");
    }

    @Test
    void showsNoFileNameForAnAddressThatEndsInAStepUp() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());

        assertThat(paths.relative(json("{\"uri\": \"..\"}"), json("{}"))).isEmpty();
        assertThat(paths.relative(json("{\"uri\": \"/a/b/..\"}"), json("{}"))).isEmpty();
    }

    @Test
    void resolvesAddressesThroughAChainOfBases() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());
        JsonNode bases = json("{\"ROOT\": {\"uri\": \"src/\", \"uriBaseId\": \"\"}, "
                + "\"SUB\": {\"uri\": \"main/\", \"uriBaseId\": \"ROOT\"}}");

        assertThat(paths.relative(json("{\"uri\": \"App.java\", \"uriBaseId\": \"SUB\"}"), bases))
                .isEqualTo("src/main/App.java");
    }

    @Test
    void stopsWhenBasesNameEachOther() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());
        JsonNode bases = json("{\"A\": {\"uri\": \"x/\", \"uriBaseId\": \"B\"}, \"B\": {\"uri\": \"y/\", \"uriBaseId\": \"A\"}}");

        assertThat(paths.relative(json("{\"uri\": \"f.txt\", \"uriBaseId\": \"A\"}"), bases)).endsWith("f.txt");
    }

    @Test
    void decodesPercentEscapesButKeepsAPlusSign() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());

        assertThat(paths.relative(json("{\"uri\": \"my%20file+1.java\"}"), json("{}"))).isEqualTo("my file+1.java");
    }

    @Test
    void keepsAnAddressWhoseEscapeIsBroken() {
        SourcePaths paths = SourcePaths.under(Path.of("project").toAbsolutePath());

        assertThat(paths.relative(json("{\"uri\": \"bad%zz.java\"}"), json("{}"))).isEqualTo("bad%zz.java");
    }

    // Only Unix has a root that is a bare slash; on Windows the root is a drive, which the other tests cover.
    @Test
    @DisabledOnOs(OS.WINDOWS)
    void treatsTheRootOfTheFileSystemAsEverythingBelowIt() {
        SourcePaths root = SourcePaths.under(Path.of("/").toAbsolutePath().getRoot());

        assertThat(root.relative(json("{\"uri\": \"file:///a/b/C.java\"}"), json("{}"))).isEqualTo("a/b/C.java");
    }

    // A drive letter is only part of a path on Windows; elsewhere "C:/project" is a relative path.
    @Test
    @EnabledOnOs(OS.WINDOWS)
    void matchesDriveLettersWhateverTheirCase() {
        SourcePaths paths = SourcePaths.under(Path.of("C:/project"));

        assertThat(paths.relative(json("{\"uri\": \"file:///c:/project/src/A.java\"}"), json("{}")))
                .isEqualTo("src/A.java");
    }
}
