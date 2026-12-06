// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brekquater.api.rules.evidence.UnreadableReportException;
import io.swagger.v3.oas.models.media.Schema;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BaselineAndSchemaFactsTest {

    private static final String OPENAPI_30 = """
            {"openapi": "3.0.3", "info": {"title": "Orders", "version": "1.0.0"}, "paths": {}}
            """;

    @Test
    void readsAnOpenApi30DocumentWithItsOwnRules() {
        BaselineDocumentReader.Read read = BaselineDocumentReader.read(stream(OPENAPI_30.getBytes(StandardCharsets.UTF_8)));

        assertThat(read.model().getOpenapi()).isEqualTo("3.0.3");
    }

    @Test
    void refusesJsonThatIsNotValid() {
        assertThatThrownBy(() -> BaselineDocumentReader.read(stream("{\"openapi\": ".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(UnreadableReportException.class)
                .hasMessage("It is not valid JSON.");
    }

    @Test
    void refusesAnOpenApiFieldThatIsNotAValidDocument() {
        String broken = "{\"openapi\": \"3.1.0\", \"info\": 5, \"paths\": 7}";

        assertThatThrownBy(() -> BaselineDocumentReader.read(stream(broken.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(UnreadableReportException.class)
                .hasMessage("It is JSON or YAML, but not a readable OpenAPI document.");
    }

    @Test
    void stripsAByteOrderMarkBeforeReading() {
        byte[] withMark = concat(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF},
                OPENAPI_30.getBytes(StandardCharsets.UTF_8));

        assertThat(BaselineDocumentReader.read(stream(withMark)).model().getOpenapi()).isEqualTo("3.0.3");
    }

    @Test
    void refusesUtf16WithAMarkAndWithoutOne() {
        byte[] marked = {(byte) 0xFF, (byte) 0xFE, '{', 0};
        byte[] unmarked = {'{', 0, '"', 0};

        assertThatThrownBy(() -> BaselineDocumentReader.read(stream(marked)))
                .hasMessageContaining("UTF-16");
        assertThatThrownBy(() -> BaselineDocumentReader.read(stream(unmarked)))
                .hasMessageContaining("UTF-16");
    }

    @Test
    void readsAShortInputWithoutMistakingItForUtf16() {
        assertThatThrownBy(() -> BaselineDocumentReader.read(stream(new byte[] {'{'})))
                .isInstanceOf(UnreadableReportException.class)
                .hasMessage("It is not valid JSON.");
    }

    @Test
    void readsAnEmptyInputAsNotValid() {
        assertThatThrownBy(() -> BaselineDocumentReader.read(stream(new byte[0])))
                .isInstanceOf(UnreadableReportException.class)
                .hasMessage("It has no openapi field, so it is not an OpenAPI document.");
    }

    @Test
    void describesASchemaWithItsTypesAndComposition() {
        Schema<?> object = new Schema<>();
        object.setType("object");
        Schema<?> composed = new Schema<>();
        composed.setAllOf(List.of(object));

        assertThat(SchemaFacts.types(object)).containsExactly("object");
        assertThat(SchemaFacts.of(composed).hasComposition()).isTrue();
    }

    @Test
    void readsTypesGivenInTheOpenApi31Form() {
        Schema<?> schema = new Schema<>();
        schema.setTypes(Set.of("string", "null"));

        assertThat(SchemaFacts.types(schema)).containsExactlyInAnyOrder("string", "null");
    }

    private static ByteArrayInputStream stream(byte[] bytes) {
        return new ByteArrayInputStream(bytes);
    }

    private static byte[] concat(byte[] first, byte[] second) {
        byte[] joined = new byte[first.length + second.length];
        System.arraycopy(first, 0, joined, 0, first.length);
        System.arraycopy(second, 0, joined, first.length, second.length);
        return joined;
    }
}
