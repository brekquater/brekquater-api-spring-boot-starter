// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.ApiExample;
import com.brekquater.api.rules.OpenApiContext;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApiDocumentTest {

    // swagger-core converts or drops a value of the wrong type while it reads an OpenAPI 3.0 schema.
    @Test
    void checksTheExamplesAndDefaultsOfA30SchemaAsTheyAreWritten() {
        List<ApiExample> examples = examplesOf("""
                openapi: 3.0.3
                info: {title: Orders API, version: "1.0"}
                paths: {}
                components:
                  schemas:
                    Order:
                      type: object
                      properties:
                        count: {type: integer, example: many}
                        paid: {type: boolean, example: maybe}
                        note: {type: string, example: 5}
                        day: {type: string, format: date, default: 7}
                        total: {type: number, default: free}
                """);

        assertThat(examples).hasSize(5).allSatisfy(example -> assertThat(example.problems()).isNotEmpty());
    }

    @Test
    void acceptsWrittenValuesThatMatchTheirSchema() {
        List<ApiExample> examples = examplesOf("""
                openapi: 3.0.3
                info: {title: Orders API, version: "1.0"}
                paths: {}
                components:
                  schemas:
                    Order:
                      type: object
                      properties:
                        count: {type: integer, example: 7}
                        at: {type: string, format: date-time, example: '2026-01-01T10:00:00Z'}
                        id: {type: string, format: uuid, default: 123e4567-e89b-12d3-a456-426614174000}
                """);

        assertThat(examples).hasSize(3).allSatisfy(example -> assertThat(example.problems()).isEmpty());
    }

    @Test
    void countsAnExampleOfTheWrongTypeAsShownOnItsBody() {
        OpenApiContext document = contextOf("""
                openapi: 3.0.3
                info: {title: Orders API, version: "1.0"}
                paths:
                  /orders:
                    get:
                      responses:
                        '200':
                          description: OK
                          content:
                            application/json:
                              schema: {$ref: '#/components/schemas/Order'}
                components:
                  schemas:
                    Order:
                      type: object
                      properties:
                        count: {type: integer, example: many}
                """);

        assertThat(document.operations().get(0).responses().get(0).content().get(0).hasExample()).isTrue();
    }

    @Test
    void leavesOutTheEnumValuesThatCannotBeReadAsTheirType() {
        OpenApiContext document = contextOf("""
                openapi: 3.0.3
                info: {title: Orders API, version: "1.0"}
                paths: {}
                components:
                  schemas:
                    Order:
                      type: object
                      properties:
                        count: {type: integer, enum: [1, many], example: 2}
                        paid: {type: boolean, enum: [maybe]}
                        day: {type: string, format: date, enum: [someday]}
                """);

        assertThat(document.examples()).singleElement().satisfies(example -> assertThat(example.problems()).isNotEmpty());
    }

    private static List<ApiExample> examplesOf(String yaml) {
        return contextOf(yaml).examples();
    }

    private static OpenApiContext contextOf(String yaml) {
        return ApiDocument.read(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))).context();
    }
}
