// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ResourceLimitRulesTest {

    private static final String SPEC = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
            """;

    @Nested
    class RequestArrayHasMaxItemsTest {

        private final RequestArrayHasMaxItems rule = new RequestArrayHasMaxItems();

        @Test
        void passesALimitedListAndLeavesResponsesAlone() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {parameters: [{name: id, in: query, schema: {type: array, maxItems: 10, items: {type: integer}}}], responses: {'200': {description: OK, content: {application/json: {schema: {type: array}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsAnUnlimitedListInAPathParameterAndInAReferencedBody() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                      /orders:
                        parameters: [{name: id, in: query, schema: {type: array}}]
                        post: {requestBody: {content: {application/json: {schema: {$ref: '#/components/schemas/Order'}}}}}
                    components:
                      schemas:
                        Order: {properties: {lines: {$ref: '#/components/schemas/Lines'}}}
                        Lines: {type: array}
                    """);

            assertThat(result.failingLocations())
                    .containsExactly("/components/schemas/Lines", "/paths/~1orders/parameters/0/schema");
        }

        @Test
        void skipsAPathThatIsOnlyNamedLikeAParameterList() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    parameters: {get: {responses: {'200': {description: OK, content: {application/json: {schema: {type: array}}}}}}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }
    }

    @Nested
    class RequestStringHasMaxLengthTest {

        private final RequestStringHasMaxLength rule = new RequestStringHasMaxLength();

        @Test
        void passesALimitedStringAndAConstant() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {post: {requestBody: {content: {application/json: {schema: {properties: {name: {type: string, maxLength: 40}, kind: {type: string, const: order}}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(2);
        }

        @Test
        void reportsAnUnlimitedStringThatMayAlsoBeNull() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {parameters: [{name: q, in: query, schema: {type: [string, 'null']}}]}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get/parameters/0/schema");
        }

        @Test
        void skipsStringsWithAListOfValuesOrAFormat() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {parameters: [{name: a, in: query, schema: {type: string, enum: [x]}}, {name: b, in: query, schema: {type: string, format: uuid}}]}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }
    }

    @Nested
    class ApiDocumentsRateLimitTest {

        private final ApiDocumentsRateLimit rule = new ApiDocumentsRateLimit();

        @Test
        void passesWhenOneOperationDocuments429() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK}}}, post: {responses: {'429': {description: Slow down}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsADocumentThatNeverMentionsIt() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'4XX': {description: No}, default: {description: Failed}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths");
        }

        @Test
        void skipsADocumentWithoutOperations() {
            RuleFixture result = RuleFixture.evaluate(rule, """
                    openapi: 3.1.0
                    info: {title: Orders API, version: "1.0"}
                    paths: {}
                    """);

            assertThat(result.applicableTargets()).isZero();
        }
    }
}
