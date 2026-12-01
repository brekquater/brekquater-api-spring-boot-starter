// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DocumentLinesTest {

    @TempDir
    Path project;

    private DocumentLines lines(String content) throws IOException {
        return DocumentLines.of(Files.writeString(project.resolve("openapi"), content));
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
