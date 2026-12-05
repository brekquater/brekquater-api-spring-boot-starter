// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ErrorStatusRulesTest {

    private static final String SPEC = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
            """;

    @Nested
    class SecuredOperationDocuments401Test {

        private final SecuredOperationDocuments401 rule = new SecuredOperationDocuments401();

        @Test
        void passesSecuredOperationsThatDocument401AsACodeARangeOrDefault() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /a: {get: {security: [{key: []}], responses: {'401': {description: No}}}}
                    /b: {get: {security: [{key: []}], responses: {'4XX': {description: No}}}}
                    /c: {get: {security: [{key: []}], responses: {default: {description: No}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(3);
        }

        @Test
        void reportsASecuredOperationWithout401() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {security: [{key: []}], responses: {'404': {description: No}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get");
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void skipsOperationsAnyoneMayCall() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /open: {get: {security: [], responses: {'200': {description: OK}}}}
                    /optional: {get: {security: [{}, {key: []}], responses: {'200': {description: OK}}}}
                    /public: {get: {security: [{key: []}], x-brekquater-public: true, responses: {'200': {description: OK}}}}
                    /none: {get: {responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(0);
        }
    }

    @Test
    void appliesTheSecurityTheDocumentDeclaresForEveryOperation() {
        RuleFixture result = RuleFixture.evaluate(new SecuredOperationDocuments401(), """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0"}
                security: [{key: []}]
                paths:
                  /orders: {get: {responses: {'200': {description: OK}}}}
                """);

        assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get");
    }

    @Nested
    class OperationWithInputDocuments400Test {

        private final OperationWithInputDocuments400 rule = new OperationWithInputDocuments400();

        @Test
        void passesInputThatDocumentsARejection() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /a: {get: {parameters: [{name: q, in: query, schema: {type: string}}], responses: {'400': {description: No}}}}
                    /b: {post: {requestBody: {content: {application/json: {}}}, responses: {'422': {description: No}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(2);
        }

        @Test
        void reportsInputWithOnlyOtherResponses() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {post: {requestBody: {content: {application/json: {}}}, responses: {'404': {description: No}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/post");
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void skipsAnOperationThatTakesNothing() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(0);
        }
    }

    @Nested
    class PathParameterOperationDocuments404Test {

        private final PathParameterOperationDocuments404 rule = new PathParameterOperationDocuments404();

        @Test
        void passesAPathParameterThatDocuments404() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders/{id}: {get: {responses: {'404': {description: No}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsAPathParameterWithout404() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders/{id}: {get: {responses: {'400': {description: No}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders~1{id}/get");
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void skipsAPathWithoutParameters() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(0);
        }
    }

    @Nested
    class SuccessBodyHasNoErrorFieldsTest {

        private final SuccessBodyHasNoErrorFields rule = new SuccessBodyHasNoErrorFields();

        @Test
        void passesASuccessBodyOfData() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK, content: {application/json: {schema: {properties: {id: {type: string}}}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsErrorFieldsInASuccessBodyWrittenInAnyCaseStyle() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK, content: {'*/*': {schema: {properties: {error_code: {type: string}}}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get/responses/200/content/*~1*/schema");
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void skipsErrorBodiesAndBodiesWithoutASchema() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {get: {responses: {'200': {description: OK, content: {application/json: {}}}, '400': {description: No, content: {application/json: {schema: {properties: {error: {type: string}}}}}}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(0);
        }
    }

    @Test
    void readsTheBodyOfASharedResponse() {
        RuleFixture result = RuleFixture.evaluate(new SuccessBodyHasNoErrorFields(), """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0"}
                paths:
                  /orders: {get: {responses: {'200': {$ref: '#/components/responses/Reply'}}}}
                components:
                  responses:
                    Reply: {description: OK, content: {application/json: {schema: {properties: {error: {type: string}}}}}}
                """);

        assertThat(result.failingLocations())
                .containsExactly("/paths/~1orders/get/responses/200/content/application~1json/schema");
    }

    @Test
    void leavesABodyThatIsNotJsonAlone() {
        RuleFixture result = RuleFixture.evaluate(new SuccessBodyHasNoErrorFields(), """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0"}
                paths:
                  /orders: {get: {responses: {'200': {description: OK, content: {text/xml: {schema: {properties: {success: {type: boolean}}}}}}}}}
                """);

        assertThat(result.applicableTargets()).isZero();
    }

    @Test
    void followsAReferenceToTheSchemaOfASuccessBody() {
        RuleFixture result = RuleFixture.evaluate(new SuccessBodyHasNoErrorFields(), """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0"}
                paths:
                  /orders:
                    get:
                      responses:
                        '200': {description: OK, content: {application/json: {schema: {$ref: '#/components/schemas/Reply'}}}}
                components:
                  schemas:
                    Reply: {allOf: [{properties: {success: {type: boolean}}}]}
                """);

        assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get/responses/200/content/application~1json/schema");
    }
}
