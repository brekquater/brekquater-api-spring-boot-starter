// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.Rule;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SchemaDesignRulesTest {

    private static RuleFixture schemas(Rule rule, String schemas) {
        return RuleFixture.evaluate(rule, """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0.0"}
                paths: {}
                components:
                  schemas:
                """ + schemas.indent(4));
    }

    private static RuleFixture response(Rule rule, String schema) {
        return RuleFixture.evaluate(rule, """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0.0"}
                paths:
                  /orders:
                    get:
                      responses:
                        '200':
                          description: OK
                          content:
                            application/json:
                              schema: %s
                """.formatted(schema));
    }

    @Nested
    class NumbersDeclareFormatTest {

        private final NumbersDeclareFormat rule = new NumbersDeclareFormat();

        @Test
        void passesNumbersWithAFormat() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        count: {type: integer, format: int32}
                        price: {type: number, format: decimal}
                        name: {type: string}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }

        @Test
        void reportsOneFindingPerSchemaListingTheNumbers() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        count: {type: integer}
                        price: {type: number}
                        paid: {type: number, format: double}
                    """);

            assertThat(result.failingLocations()).containsExactly("/components/schemas/Order");
            assertThat(result.messages()).containsExactly("These numbers declare no format: count, price.");
        }
    }

    @Nested
    class InlineEnumsAreSharedTest {

        private final InlineEnumsAreShared rule = new InlineEnumsAreShared();

        @Test
        void reportsTheSameEnumWrittenInTwoPlaces() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        status: {type: string, enum: [OPEN, CLOSED]}
                    Invoice:
                      type: object
                      properties:
                        state: {type: string, enum: [CLOSED, OPEN]}
                    """);

            assertThat(result.failingLocations()).containsExactlyInAnyOrder(
                    "/components/schemas/Invoice/properties/state", "/components/schemas/Order/properties/status");
            assertThat(result.messages().get(0)).isEqualTo("The enum CLOSED, OPEN is written inline in 2 places.");
        }

        @Test
        void passesEnumsThatAreDifferentOrNamed() {
            RuleFixture result = schemas(rule, """
                    Status:
                      type: string
                      enum: [OPEN, CLOSED]
                    Order:
                      type: object
                      properties:
                        status: {$ref: '#/components/schemas/Status'}
                        colour: {type: string, enum: [RED, GREEN]}
                        size: {type: string, enum: [S, M]}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }

        @Test
        void leavesSingleValueEnumsAlone() {
            RuleFixture result = schemas(rule, """
                    A:
                      type: object
                      properties:
                        kind: {type: string, enum: [A]}
                    B:
                      type: object
                      properties:
                        kind: {type: string, enum: [A]}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class JsonSuccessIsObjectTest {

        private final JsonSuccessIsObject rule = new JsonSuccessIsObject();

        @Test
        void passesAnObject() {
            RuleFixture result = response(rule, "{type: object, properties: {items: {type: array, items: {type: string}}}}");

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsAnArrayAtTheTopLevel() {
            RuleFixture result = response(rule, "{type: array, items: {type: string}}");

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/get");
            assertThat(result.messages()).containsExactly("The 200 response is a JSON array or value at the top level, not an object.");
        }

        @Test
        void reportsAPrimitiveButNotAReference() {
            assertThat(response(rule, "{type: string}").failingLocations()).hasSize(1);
            assertThat(response(rule, "{$ref: '#/components/schemas/Order'}").failingLocations()).isEmpty();
        }
    }

    @Nested
    class EnumValuesShareCasingTest {

        private final EnumValuesShareCasing rule = new EnumValuesShareCasing();

        @Test
        void reportsAnEnumWhoseStyleDiffersFromTheMajority() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        status: {type: string, enum: [IN_PROGRESS, DONE_LATER]}
                        kind: {type: string, enum: [FAST_LANE, SLOW_LANE]}
                        mode: {type: string, enum: [fastLane, slowLane]}
                    """);

            assertThat(result.failingLocations()).containsExactly("/components/schemas/Order/properties/mode");
            assertThat(result.messages()).containsExactly(
                    "Enum values fastLane, slowLane are camelCase, while most enum values are UPPER_SNAKE_CASE.");
        }

        @Test
        void letsUpperSnakeCaseWinATie() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        status: {type: string, enum: [IN_PROGRESS, DONE_LATER]}
                        mode: {type: string, enum: [fastLane, slowLane]}
                    """);

            assertThat(result.failingLocations()).containsExactly("/components/schemas/Order/properties/mode");
        }

        @Test
        void doesNotApplyWithoutEnums() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        id: {type: string}
                    """);

            assertThat(result.applicableTargets()).isZero();
        }

        @Test
        void ignoresSingleWordValues() {
            RuleFixture result = schemas(rule, """
                    Order:
                      type: object
                      properties:
                        status: {type: string, enum: [open, closed]}
                        kind: {type: string, enum: [FAST_LANE, SLOW_LANE]}
                        other: {type: string, enum: [FAST_LANE, RED]}
                        title: {type: string, enum: [Open, Closed]}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class SchemaNamesAreIdentifiersTest {

        private final SchemaNamesAreIdentifiers rule = new SchemaNamesAreIdentifiers();

        @Test
        void reportsAQualifiedName() {
            RuleFixture result = schemas(rule, """
                    com.example.Order:
                      type: object
                    Invoice:
                      type: object
                    my-dto:
                      type: object
                    """);

            assertThat(result.failingLocations()).containsExactly(
                    "/components/schemas/com.example.Order", "/components/schemas/my-dto");
            assertThat(result.messages().get(0)).isEqualTo("The schema name com.example.Order is not a plain identifier.");
            assertThat(result.applicableTargets()).isEqualTo(3);
        }
    }
}
