// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DocumentLinesTest {

    @TempDir
    Path project;

    private final List<String> warnings = new ArrayList<>();

    private DocumentLines lines(String content) throws IOException {
        return DocumentLines.of(Files.writeString(project.resolve("openapi"), content), warnings::add);
    }

    @Test
    void findsTheLineAMemberOrListItemStartsOnInYaml() throws IOException {
        DocumentLines lines = lines("""
                openapi: 3.1.0
                servers:
                  - url: http://a.example.com
                  - url: http://b.example.com
                paths:
                  /orders:
                    get:
                      summary: List
                """);

        assertThat(lines.lineOf("/servers/1")).isEqualTo(4);
        assertThat(lines.lineOf("/paths/~1orders/get")).isEqualTo(7);
    }

    @Test
    void findsTheLineInJsonThatStartsWithAByteOrderMark() throws IOException {
        DocumentLines lines = lines("\uFEFF{\n  \"openapi\": \"3.1.0\",\n  \"info\": {\n"
                + "    \"title\": \"A\"\n  }\n}\n");

        assertThat(lines.lineOf("/info")).isEqualTo(3);
        assertThat(lines.lineOf("/info/title")).isEqualTo(4);
    }

    @Test
    void readsAFileWithBytesThatAreNotUtf8() throws IOException {
        Path latin1 = Files.write(project.resolve("openapi"),
                "openapi: 3.1.0\ninfo: {title: Caf\u00e9}\npaths: {}\n".getBytes(StandardCharsets.ISO_8859_1));

        DocumentLines lines = DocumentLines.of(latin1, warnings::add);

        assertThat(lines.lineOf("/paths")).isEqualTo(3);
        assertThat(warnings).isEmpty();
    }

    @Test
    void warnsAndKeepsTheLinesItFoundWhenTheRestCannotBeRead() throws IOException {
        DocumentLines lines = lines("openapi: 3.1.0\ninfo: {title: A}\npaths: [unclosed\n");

        assertThat(lines.lineOf("/info")).isEqualTo(2);
        assertThat(warnings).singleElement().asString().contains("could not be found");
    }

    @Test
    void usesTheClosestPlaceAboveOneTheFileDoesNotHave() throws IOException {
        DocumentLines lines = lines("openapi: 3.1.0\ninfo:\n  title: A\n");

        assertThat(lines.lineOf("/info/contact")).isEqualTo(2);
        assertThat(lines.lineOf("/paths")).isEqualTo(1);
    }

    @Test
    void readsAYamlFileLargerThanSnakeYamlsDefaultLimit() throws IOException {
        DocumentLines lines = lines("x-notes: '" + "a".repeat(3_500_000) + "'\ninfo: {}\n");

        assertThat(lines.lineOf("/info")).isEqualTo(2);
    }
}
