// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** A request body shared through {@code components/requestBodies} is checked like one written in the operation. */
class SharedRequestBodyRulesTest {

    private static final String SHARED = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
              /orders:
                post: {requestBody: {$ref: '#/components/requestBodies/Order'}}
              /drafts:
                post: {requestBody: {$ref: '#/components/requestBodies/Order'}}
            components:
              requestBodies:
                Order:
                  content:
                    application/json:
                      schema:
                        properties:
                          note: {type: string, example: 5}
                          lines: {$ref: '#/components/schemas/Lines'}
                Unused:
                  content: {application/json: {schema: {properties: {code: {type: string}}}}}
              schemas:
                Lines: {type: array}
            """;

    private static final String BODY = "/components/requestBodies/Order/content/application~1json/schema/properties/";

    @Test
    void checksTheSchemasOfASharedBodyOnceAndLeavesAnUnusedOneAlone() {
        assertThat(RuleFixture.evaluate(new RequestStringHasMaxLength(), SHARED).failingLocations())
                .containsExactly(BODY + "note");
        assertThat(RuleFixture.evaluate(new RequestArrayHasMaxItems(), SHARED).failingLocations())
                .containsExactly("/components/schemas/Lines");
    }

    @Test
    void checksTheExamplesOfASharedBody() {
        assertThat(RuleFixture.evaluate(new SchemaExampleMatchesSchema(), SHARED).failingLocations())
                .containsExactly(BODY + "note/example");
    }

    @Test
    void checksTheMediaTypesOfASharedBodyOnEveryOperationThatUsesIt() {
        RuleFixture result = RuleFixture.evaluate(new JsonBodyHasExample(), SHARED);

        assertThat(result.applicableTargets()).isEqualTo(2);
    }

    @Test
    void ignoresAReferenceToABodyThatDoesNotExist() {
        RuleFixture result = RuleFixture.evaluate(new RequestStringHasMaxLength(), """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0"}
                paths:
                  /orders: {post: {requestBody: {$ref: '#/components/requestBodies/Gone'}}}
                """);

        assertThat(result.applicableTargets()).isZero();
    }
}
