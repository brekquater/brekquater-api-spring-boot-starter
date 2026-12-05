// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DocumentationDetailRulesTest {

    private static final String SPEC = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
            """;

    private static final String BODY = "/paths/~1orders/get/responses/200/content/application~1json";

    @Nested
    class ParameterHasDescriptionTest {

        private final ParameterHasDescription rule = new ParameterHasDescription();

        @Test
        void passesParametersThatAreDescribedAlsoThroughAReference() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                      /orders: {get: {parameters: [{name: page, in: query, description: Page number}, {$ref: '#/components/parameters/Size'}]}}
                    components:
                      parameters:
                        Size: {name: size, in: query, description: Page size}
                    """);

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsAParameterWithoutOrWithABlankDescription() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {parameters: [{name: page, in: query}]}}
                    /jobs: {parameters: [{name: size, in: query, description: " "}], get: {}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1jobs/get", "/paths/~1orders/get");
        }

        @Test
        void judgesTheParameterTheOperationRedefinesInsteadOfThePathsOne() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {parameters: [{name: size, in: query}], get: {parameters: [{name: size, in: query, description: Page size}]}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
        }

        @Test
        void skipsOperationsWithoutParameters() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }
    }

    @Nested
    class TagIsNotGeneratedNameTest {

        private final TagIsNotGeneratedName rule = new TagIsNotGeneratedName();

        @Test
        void passesWrittenTagsAndOperationsWithoutTags() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {tags: [Orders]}, post: {}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
        }

        @Test
        void reportsTheTagSpringdocDerivesFromTheClassName() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {tags: [Orders, orders-controller]}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get");
        }

        @Test
        void passesATagThatOnlyMentionsControllers() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {tags: [Controllers, controller]}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class JsonBodyHasExampleTest {

        private final JsonBodyHasExample rule = new JsonBodyHasExample();

        @Test
        void passesAnExampleOnTheMediaType() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK, content: {application/json: {example: {}, schema: {type: object}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void passesAnExampleOnAPropertyOfTheItemsOfAReferencedList() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                      /orders: {get: {responses: {'200': {description: OK, content: {application/json: {schema: {type: array, items: {$ref: '#/components/schemas/Order'}}}}}}}}
                    components:
                      schemas:
                        Order: {properties: {id: {type: string, examples: ['1001']}, next: {$ref: '#/components/schemas/Order'}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }

        @Test
        void passesExamplesOnTheItemsOfAPropertyAndOnTheValuesOfAMap() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /tags: {get: {responses: {'200': {description: OK, content: {application/json: {schema: {properties: {tags: {type: array, items: {type: string, examples: [a]}}}}}}}}}}
                    /totals: {get: {responses: {'200': {description: OK, content: {application/json: {schema: {type: object, additionalProperties: {type: integer, examples: [2]}}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(2);
        }

        @Test
        void skipsBareStringsSuchAsFileDownloads() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /file: {get: {responses: {'200': {description: OK, content: {'*/*': {schema: {type: string, format: binary}}}}}}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }

        @Test
        void reportsABodyWithoutAnyExample() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                      /orders: {get: {responses: {'200': {description: OK, content: {application/json: {schema: {$ref: '#/components/schemas/Node'}}}}}}}
                    components:
                      schemas:
                        Node: {allOf: [{$ref: '#/components/schemas/Node'}, {properties: {id: {type: string}}}]}
                    """);

            assertThat(result.failingLocations()).containsExactly(BODY);
        }

        @Test
        void skipsProblemDetailsBecauseTheirShapeIsStandard() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'404': {description: Not Found, content: {Application/Problem+JSON: {schema: {type: object}}}}}}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }

        @Test
        void skipsBodiesThatAreNotJsonOrHaveNoSchema() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK, content: {text/csv: {schema: {type: string}}, application/json: {}}}}}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }
    }

    @Nested
    class CollectionSegmentIsPluralTest {

        private final CollectionSegmentIsPlural rule = new CollectionSegmentIsPlural();

        @Test
        void passesPluralAndIrregularCollections() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders/{id}: {get: {}}
                    /sales-data/{id}: {get: {}}
                    /orderItems/{id}: {get: {}}
                    /people/{id}: {get: {}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(4);
        }

        @Test
        void reportsASingularNameBeforeAParameter() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /order/{id}: {get: {}}
                    /orders/{id}/orderItem/{item}: {get: {}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1order~1{id}", "/paths/~1orders~1{id}~1orderItem~1{item}");
        }

        @Test
        void skipsVersionSegmentsAndPathsWithoutAnItem() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /v1/{id}: {get: {}}
                    /status: {get: {}}
                    /{tenant}/{id}: {get: {}}
                    /users/by-email/{email}: {get: {}}
                    /orders/byNumber/{number}: {get: {}}
                    """.indent(2));

            assertThat(result.applicableTargets()).isZero();
        }
    }
}
