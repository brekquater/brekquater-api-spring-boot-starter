// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LimitAndCreationRulesTest {

    private static final String SPEC = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
            """;

    @Test
    void reportsAPageSizeWithoutAMaximum() {
        RuleFixture result = RuleFixture.evaluate(new PageSizeHasMaximum(), SPEC + """
                /orders: {get: {parameters: [{name: page_size, in: query, schema: {type: integer}}]}}
                /items: {get: {parameters: [{name: limit, in: query}]}}
                """.indent(2));

        assertThat(result.failingLocations()).containsExactly("/paths/~1items/get", "/paths/~1orders/get");
    }

    @Test
    void passesABoundedPageSizeAndSkipsOtherParameters() {
        RuleFixture result = RuleFixture.evaluate(new PageSizeHasMaximum(), SPEC + """
                /a: {get: {parameters: [{name: size, in: query, schema: {type: integer, maximum: 100}}]}}
                /b: {get: {parameters: [{name: limit, in: query, schema: {type: integer, exclusiveMaximum: 101}}]}}
                /c: {get: {parameters: [{name: perPage, in: query, schema: {$ref: '#/components/schemas/Size'}}]}}
                /d: {get: {parameters: [{name: size, in: header}, {name: sort, in: query}]}}
                """.indent(2));

        assertThat(result.failingLocations()).isEmpty();
        assertThat(result.applicableTargets()).isEqualTo(3);
    }

    @Test
    void reportsARequestNumberWithoutBothBounds() {
        RuleFixture result = RuleFixture.evaluate(new RequestNumberHasBounds(), SPEC + """
                /orders:
                  get:
                    parameters:
                      - {name: a, in: query, schema: {type: integer, minimum: 1}}
                      - {name: b, in: query, schema: {type: number, maximum: 9}}
                      - {name: c, in: query, schema: {type: integer, exclusiveMinimum: 0, exclusiveMaximum: 9}}
                      - {name: d, in: query, schema: {type: integer, enum: [1, 2]}}
                """.indent(2));

        assertThat(result.failingLocations())
                .containsExactly("/paths/~1orders/get/parameters/0/schema", "/paths/~1orders/get/parameters/1/schema");
        assertThat(result.applicableTargets()).isEqualTo(3);
    }

    @Test
    void leavesOutAPathParameterBecauseItNamesAResource() {
        RuleFixture result = RuleFixture.evaluate(new RequestNumberHasBounds(), SPEC + """
                /orders/{id}:
                  parameters: [{name: id, in: path, required: true, schema: {type: integer}}]
                  get:
                    parameters: [{name: version, in: path, required: true, schema: {type: integer}}, {name: page, in: query, schema: {type: integer, minimum: 0}}]
                """.indent(2));

        assertThat(result.failingLocations()).containsExactly("/paths/~1orders~1{id}/get/parameters/1/schema");
        assertThat(result.applicableTargets()).isEqualTo(1);
    }

    @Test
    void namesTheServerOwnedFieldsACreationBodyLetsTheClientSet() {
        RuleFixture result = RuleFixture.evaluate(new CreationBodyHasNoServerFields(), SPEC + """
                  /orders:
                    post:
                      requestBody: {content: {application/json: {schema: {$ref: '#/components/schemas/Order'}}}}
                      responses: {'201': {description: Created}}
                components:
                  schemas:
                    Audit: {properties: {created_at: {type: string}}}
                    Order:
                      allOf:
                        - {$ref: '#/components/schemas/Audit'}
                        - {properties: {id: {type: string}, total: {type: integer}}}
                """);

        assertThat(result.messages())
                .containsExactly("The body that creates the resource lets the client set: created_at, id.");
    }

    @Test
    void passesReadOnlyFieldsAndSkipsAPostThatDoesNotCreate() {
        RuleFixture result = RuleFixture.evaluate(new CreationBodyHasNoServerFields(), SPEC + """
                /orders:
                  post:
                    requestBody: {content: {application/json: {schema: {properties: {id: {type: string, readOnly: true}}}}}}
                    responses: {'201': {description: Created}}
                /searches:
                  post:
                    requestBody: {content: {application/json: {schema: {properties: {id: {type: string}}}}}}
                    responses: {'200': {description: OK}}
                """.indent(2));

        assertThat(result.failingLocations()).isEmpty();
        assertThat(result.applicableTargets()).isEqualTo(1);
    }

    @Test
    void asksACreatedResponseForALocationHeader() {
        RuleFixture result = RuleFixture.evaluate(new CreatedResponseHasLocation(), SPEC + """
                /a: {post: {responses: {'201': {description: Created}}}}
                /b: {post: {responses: {'201': {description: Created, headers: {Location: {schema: {type: string}}}}}}}
                /c: {post: {responses: {'200': {description: OK}}}}
                """.indent(2));

        assertThat(result.failingLocations()).containsExactly("/paths/~1a/post");
        assertThat(result.applicableTargets()).isEqualTo(2);
    }

    @Test
    void reportsMoneyHeldInAFloatingPointNumber() {
        RuleFixture result = RuleFixture.evaluate(new MoneyIsNotFloatingPoint(), SPEC + """
                  /invoices:
                    get: {responses: {'200': {description: OK, content: {application/json: {schema: {$ref: '#/components/schemas/Invoice'}}}}}}
                components:
                  schemas:
                    Invoice:
                      properties:
                        totalPrice: {type: number, format: double}
                        unit_cost: {type: number, format: float}
                        amount: {type: number, format: decimal}
                        feedback: {type: number, format: double}
                        priceCount: {type: number, format: double}
                """);

        assertThat(result.failingLocations())
                .containsExactly(
                        "/components/schemas/Invoice/properties/totalPrice",
                        "/components/schemas/Invoice/properties/unit_cost");
    }

    @Test
    void asksAnApiThatCreatesForAnIdempotencyKeyOnce() {
        RuleFixture result = RuleFixture.evaluate(new ApiDocumentsIdempotencyKey(), SPEC + """
                /a: {post: {responses: {'201': {description: Created}}}}
                /b: {post: {responses: {'201': {description: Created}}}}
                """.indent(2));

        assertThat(result.failingLocations()).containsExactly("/paths");
    }

    @Test
    void passesWhenOneCreationAcceptsAnIdempotencyKeyAndSkipsAnApiThatCreatesNothing() {
        RuleFixture accepted = RuleFixture.evaluate(new ApiDocumentsIdempotencyKey(), SPEC + """
                /a: {post: {parameters: [{name: idempotency-key, in: header}], responses: {'201': {description: Created}}}}
                /b: {post: {responses: {'201': {description: Created}}}}
                """.indent(2));
        RuleFixture readOnly = RuleFixture.evaluate(new ApiDocumentsIdempotencyKey(), SPEC + """
                /a: {get: {responses: {'200': {description: OK}}}}
                """.indent(2));

        assertThat(accepted.failingLocations()).isEmpty();
        assertThat(readOnly.applicableTargets()).isZero();
    }

    @Test
    void leavesOutACreationThatIgnoresTheIdempotencyKeyRule() {
        String draft = "/drafts: {post: {x-brekquater-ignore: [BQ-DES-026], responses: {'201': {description: Created}}}}\n";

        RuleFixture onlyDraft = RuleFixture.evaluate(new ApiDocumentsIdempotencyKey(), SPEC + draft.indent(2));
        RuleFixture another = RuleFixture.evaluate(new ApiDocumentsIdempotencyKey(), SPEC
                + (draft + "/orders: {post: {responses: {'201': {description: Created}}}}\n").indent(2));

        assertThat(onlyDraft.applicableTargets()).isZero();
        assertThat(another.failingLocations()).containsExactly("/paths");
    }

    @Test
    void asksADeprecatedOperationForTheDeprecationHeader() {
        RuleFixture result = RuleFixture.evaluate(new DeprecatedOperationSendsDeprecationHeader(), SPEC + """
                /a: {get: {deprecated: true, responses: {'200': {description: OK}}}}
                /b: {get: {deprecated: true, responses: {'200': {description: OK, headers: {Deprecation: {schema: {type: string}}}}}}}
                /c: {get: {responses: {'200': {description: OK}}}}
                """.indent(2));

        assertThat(result.failingLocations()).containsExactly("/paths/~1a/get");
        assertThat(result.applicableTargets()).isEqualTo(2);
    }
}
