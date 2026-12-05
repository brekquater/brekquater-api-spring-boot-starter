// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Schemas and examples in shared responses and parameters are checked like those written in an operation. */
class SharedResponseAndParameterRulesTest {

    private static final String SHARED = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
              /orders:
                parameters: [{$ref: '#/components/parameters/Tenant'}]
                get:
                  parameters: [{$ref: '#/components/parameters/Filter'}]
                  responses: {'200': {$ref: '#/components/responses/Found'}}
              /drafts:
                get:
                  parameters: [{$ref: '#/components/parameters/Filter'}]
                  responses: {'200': {$ref: '#/components/responses/Found'}}
            components:
              parameters:
                Filter: {name: filter, in: query, schema: {type: string}, example: 5}
                Tenant: {name: tenant, in: header, schema: {type: string, maxLength: 3}}
                Unused: {name: unused, in: query, schema: {type: string}}
              responses:
                Found:
                  description: OK
                  content:
                    application/json:
                      schema:
                        properties:
                          password: {type: string}
                          total: {type: integer, example: many}
                Unused:
                  description: OK
                  content: {application/json: {schema: {properties: {secret: {type: string}}}}}
            """;

    private static final String RESPONSE = "/components/responses/Found/content/application~1json/schema/properties/";

    @Test
    void checksTheSchemasOfSharedParametersThatAreUsed() {
        assertThat(RuleFixture.evaluate(new RequestStringHasMaxLength(), SHARED).failingLocations())
                .containsExactly("/components/parameters/Filter/schema");
    }

    @Test
    void checksTheSchemasOfSharedResponsesOnce() {
        assertThat(RuleFixture.evaluate(new SecretIsNotReturned(), SHARED).failingLocations())
                .containsExactly(RESPONSE + "password");
    }

    @Test
    void checksTheExamplesOfSharedResponses() {
        assertThat(RuleFixture.evaluate(new SchemaExampleMatchesSchema(), SHARED).failingLocations())
                .containsExactly(RESPONSE + "total/example");
    }

    @Test
    void checksTheExamplesOfSharedParameters() {
        assertThat(RuleFixture.evaluate(new ContentExampleMatchesSchema(), SHARED).failingLocations())
                .containsExactly("/components/parameters/Filter/example");
    }
}
