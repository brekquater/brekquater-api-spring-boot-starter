// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import io.swagger.v3.oas.models.OpenAPI;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class BaselineDocumentReaderTest {

    private static final String YAML = """
            openapi: 3.1.0
            info: {title: Orders API, version: 1.0.0}
            paths: {}
            """;

    private static OpenAPI read(byte[] bytes) {
        return BaselineDocumentReader.read(new ByteArrayInputStream(bytes)).model();
    }

    private static OpenAPI read(String text) {
        return read(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void readsJsonAndYamlWithOrWithoutAByteOrderMark() {
        assertThat(read("{\"openapi\": \"3.0.1\", \"info\": {\"title\": \"Orders API\", \"version\": \"1.0.0\"}}")
                .getInfo().getVersion()).isEqualTo("1.0.0");
        assertThat(read("﻿" + YAML).getOpenapi()).isEqualTo("3.1.0");
    }

    @Test
    void readsAYamlDocumentLargerThanSnakeYamlsDefaultLimit() {
        String large = YAML + "x-notes: '" + "a".repeat(3_500_000) + "'\n";

        assertThat(read(large).getOpenapi()).isEqualTo("3.1.0");
    }

    @Test
    void treatsAnOpenApiFieldThatIsNotTextAsMissing() {
        assertThatThrownBy(() -> read("{\"openapi\": {}}"))
                .isInstanceOf(UnreadableReportException.class).hasMessageContaining("no openapi field");
        assertThatThrownBy(() -> read("openapi: [1]"))
                .isInstanceOf(UnreadableReportException.class).hasMessageContaining("no openapi field");
    }

    @Test
    void refusesADocumentLargerThan50Megabytes() {
        byte[] tooLarge = new byte[ApiDocument.MAXIMUM_BYTES + 1];

        assertThatThrownBy(() -> read(tooLarge))
                .isInstanceOf(UnreadableReportException.class).hasMessage("It is larger than 50 MB.");
    }

    @Test
    void saysWhatStandsAtEachListPositionAPointerPassesThrough() {
        ApiDocument document = ApiDocument.read(new ByteArrayInputStream("""
                openapi: 3.1.0
                info: {title: Orders API, version: 1.0.0}
                servers: [{url: 'http://a.example.com', description: Old}]
                paths:
                  /orders:
                    get: {responses: {'200': {description: OK}}}
                """.getBytes(StandardCharsets.UTF_8)));

        assertThat(document.listItemsAlong(new JsonPointer("/servers/0")))
                .containsExactly("{\"description\":\"Old\",\"url\":\"http://a.example.com\"}");
        assertThat(document.listItemsAlong(new JsonPointer("/paths/~1orders/get/responses/200"))).isEmpty();
        assertThat(document.listItemsAlong(new JsonPointer("/servers/7"))).isEmpty();
    }

    @Test
    void saysWhyAFileIsNotABaseline() {
        assertThatThrownBy(() -> read(YAML.getBytes(StandardCharsets.UTF_16)))
                .isInstanceOf(UnreadableReportException.class).hasMessageContaining("UTF-16");
        assertThatThrownBy(() -> read(YAML.getBytes(StandardCharsets.UTF_16LE)))
                .isInstanceOf(UnreadableReportException.class).hasMessageContaining("UTF-16");
        assertThatThrownBy(() -> read("orders: [1, 2"))
                .isInstanceOf(UnreadableReportException.class).hasMessage("It is not valid YAML.");
        assertThatThrownBy(() -> read("{\"orders\": []}"))
                .isInstanceOf(UnreadableReportException.class).hasMessageContaining("no openapi field");
    }
}
