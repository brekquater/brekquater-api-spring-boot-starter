// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ResponseContentIsDescribedTest {

    private static final String SPEC = """
            openapi: 3.1.0
            info: {title: Sync API, version: "1.0"}
            paths:
            """;

    @Test
    void reportsFreeFormContentInsideASuccessResponse() {
        RuleFixture result = RuleFixture.evaluate(new ResponseContentIsDescribed(), SPEC + """
                  /sync:
                    get: {responses: {'200': {description: OK, content: {application/json: {schema: {$ref: '#/components/schemas/Change'}}}}}}
                components:
                  schemas:
                    JsonNode: {}
                    Change:
                      type: object
                      properties:
                        node: {$ref: '#/components/schemas/JsonNode'}
                        map: {type: object, additionalProperties: {}}
                        list: {type: array, items: {}}
                        names: {type: object, additionalProperties: {type: string}}
                        any: {}
                """);

        assertThat(result.failingLocations())
                .containsExactly(
                        "/components/schemas/Change/properties/list/items",
                        "/components/schemas/Change/properties/map/additionalProperties",
                        "/components/schemas/Change/properties/node");
    }

    @Test
    void reportsAResponseThatIsAReferenceToAnEmptySchema() {
        RuleFixture result = RuleFixture.evaluate(new ResponseContentIsDescribed(), SPEC + """
                  /raw:
                    get: {responses: {'200': {description: OK, content: {application/json: {schema: {$ref: '#/components/schemas/JsonNode'}}}}}}
                components:
                  schemas:
                    JsonNode: {}
                """);

        assertThat(result.failingLocations())
                .containsExactly("/paths/~1raw/get/responses/200/content/application~1json/schema");
    }

    @Test
    void leavesErrorBodiesAndRequestsAlone() {
        RuleFixture result = RuleFixture.evaluate(new ResponseContentIsDescribed(), SPEC + """
                  /sync:
                    post:
                      requestBody: {content: {application/json: {schema: {type: object, additionalProperties: {}}}}}
                      responses: {'400': {description: Bad, content: {application/problem+json: {schema: {type: object, additionalProperties: {}}}}}}
                """);

        assertThat(result.applicableTargets()).isZero();
    }
}
