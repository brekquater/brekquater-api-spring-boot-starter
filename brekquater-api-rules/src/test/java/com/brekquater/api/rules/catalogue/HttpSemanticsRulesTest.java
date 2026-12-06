// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.Rule;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class HttpSemanticsRulesTest {

    private static RuleFixture paths(Rule rule, String paths) {
        return RuleFixture.evaluate(rule, """
                openapi: 3.1.0
                info: {title: Orders API, version: "1.0.0"}
                paths:
                """ + paths.indent(2));
    }

    @Nested
    class PathParametersMatchTemplateTest {

        private final PathParametersMatchTemplate rule = new PathParametersMatchTemplate();

        @Test
        void passesWhenTheTemplateAndTheParametersAgree() {
            RuleFixture result = paths(rule, """
                    /orders/{id}:
                      get:
                        parameters: [{name: id, in: path, required: true, schema: {type: string}}]
                        responses: {'200': {description: OK}}
                    /orders:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(2);
        }

        @Test
        void reportsATemplateWithoutAParameter() {
            RuleFixture result = paths(rule, """
                    /orders/{id}:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders~1{id}/get");
            assertThat(result.messages()).containsExactly("The path has {id}, but the operation declares no path parameter named id.");
        }

        @Test
        void reportsAPathParameterThatIsNotInTheTemplate() {
            RuleFixture result = paths(rule, """
                    /orders:
                      get:
                        parameters: [{name: id, in: path, required: true, schema: {type: string}}]
                        responses: {'200': {description: OK}}
                    """);

            assertThat(result.messages()).containsExactly("The operation declares the path parameter id, which is not in the path.");
        }

        @Test
        void acceptsParametersDeclaredOnThePathItem() {
            RuleFixture result = paths(rule, """
                    /orders/{id}:
                      parameters: [{name: id, in: path, required: true, schema: {type: string}}]
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class OperationDocumentsSuccessResponseTest {

        private final OperationDocumentsSuccessResponse rule = new OperationDocumentsSuccessResponse();

        @Test
        void passesASuccessOrARedirect() {
            RuleFixture result = paths(rule, """
                    /a:
                      get: {responses: {'200': {description: OK}}}
                    /b:
                      get: {responses: {2XX: {description: OK}}}
                    /c:
                      get: {responses: {'302': {description: Found}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(3);
        }

        @Test
        void reportsAnOperationThatDocumentsOnlyFailures() {
            RuleFixture result = paths(rule, """
                    /a:
                      get: {responses: {'404': {description: Not found}, default: {description: Error}}}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1a/get");
            assertThat(result.messages()).containsExactly("The operation documents no success or redirect response.");
        }
    }

    @Nested
    class SuccessStatusFitsMethodTest {

        private final SuccessStatusFitsMethod rule = new SuccessStatusFitsMethod();

        @Test
        void passesStatusesThatFitTheirMethod() {
            RuleFixture result = paths(rule, """
                    /a:
                      get: {responses: {'200': {description: OK}}}
                      put: {responses: {'204': {description: No content}}}
                      delete: {responses: {'202': {description: Accepted}}}
                      post: {responses: {'201': {description: Created}}}
                      patch: {responses: {'206': {description: Partial}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }

        @Test
        void reportsACreatedGet() {
            RuleFixture result = paths(rule, """
                    /a:
                      get: {responses: {'201': {description: Created}}}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1a/get");
            assertThat(result.messages()).containsExactly("GET documents 201, which a GET does not return.");
        }

        @Test
        void reportsAPutOrDeleteThatReturnsAnUnexpectedStatus() {
            RuleFixture result = paths(rule, """
                    /a:
                      put: {responses: {'200': {description: OK}, '206': {description: Partial}}}
                      delete: {responses: {'201': {description: Created}}}
                    """);

            assertThat(result.messages()).containsExactly(
                    "PUT documents 206, which a PUT does not return.",
                    "DELETE documents 201, which a DELETE does not return.");
        }

        @Test
        void leavesRangesAndOtherCodesAlone() {
            RuleFixture result = paths(rule, """
                    /a:
                      get: {responses: {2XX: {description: OK}, '404': {description: Not found}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class NoMethodTunnellingTest {

        private final NoMethodTunnelling rule = new NoMethodTunnelling();

        @Test
        void reportsAMethodOverrideHeaderOrParameter() {
            RuleFixture result = paths(rule, """
                    /a:
                      post:
                        parameters:
                          - {name: x-http-method-override, in: header, schema: {type: string}}
                          - {name: _method, in: query, schema: {type: string}}
                        responses: {'200': {description: OK}}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1a/post");
            assertThat(result.messages()).containsExactly(
                    "The operation takes x-http-method-override, _method, which tunnel one method through another.");
        }

        @Test
        void passesOtherParametersAndTheSameNameInAnotherPlace() {
            RuleFixture result = paths(rule, """
                    /a:
                      post:
                        parameters:
                          - {name: _method, in: header, schema: {type: string}}
                          - {name: sort, in: query, schema: {type: string}}
                        responses: {'200': {description: OK}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }
    }

    @Nested
    class PathHasNoFormatExtensionTest {

        private final PathHasNoFormatExtension rule = new PathHasNoFormatExtension();

        @Test
        void reportsASegmentWithAFormatExtension() {
            RuleFixture result = paths(rule, """
                    /orders.json:
                      get: {responses: {'200': {description: OK}}}
                    /reports/{id}.PDF:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders.json", "/paths/~1reports~1{id}.PDF");
            assertThat(result.messages().get(0)).isEqualTo("Path segment orders.json ends with the format extension .json.");
        }

        @Test
        void passesOtherDotsAndTheWellKnownPrefix() {
            RuleFixture result = paths(rule, """
                    /.well-known/openid-configuration:
                      get: {responses: {'200': {description: OK}}}
                    /.well-known/jwks.json:
                      get: {responses: {'200': {description: OK}}}
                    /files/v1.2:
                      get: {responses: {'200': {description: OK}}}
                    /jsonfeed:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class PathParametersAreSeparatedTest {

        private final PathParametersAreSeparated rule = new PathParametersAreSeparated();

        @Test
        void reportsTemplatesNextToEachOther() {
            RuleFixture result = paths(rule, """
                    /orders/{year}/{month}:
                      get: {responses: {'200': {description: OK}}}
                    /orders/{a}-{b}:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).containsExactlyInAnyOrder("/paths/~1orders~1{year}~1{month}", "/paths/~1orders~1{a}-{b}");
            assertThat(result.messages().get(0)).isEqualTo("The path has path parameters with no resource name between them.");
        }

        @Test
        void passesTemplatesSeparatedByAName() {
            RuleFixture result = paths(rule, """
                    /orders/{orderId}/items/{itemId}:
                      get: {responses: {'200': {description: OK}}}
                    /orders/{id}.json:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
        }
    }

    @Nested
    class ResponseCodeIsRegisteredTest {

        private final ResponseCodeIsRegistered rule = new ResponseCodeIsRegistered();

        @Test
        void passesRegisteredCodesRangesAndDefault() {
            RuleFixture result = paths(rule, """
                    /a:
                      get:
                        responses:
                          '200': {description: OK}
                          '422': {description: Unprocessable}
                          4XX: {description: Client error}
                          default: {description: Error}
                    """);

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsACodeThatIsNotRegistered() {
            RuleFixture result = paths(rule, """
                    /a:
                      get:
                        responses:
                          '200': {description: OK}
                          '299': {description: Mine}
                          '418': {description: Teapot}
                          '600': {description: Out of range}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1a/get");
            assertThat(result.messages()).containsExactly(
                    "The response codes 299, 418, 600 are not registered HTTP status codes.");
        }
    }

    @Nested
    class TooManyRequestsHasRetryHintTest {

        private final TooManyRequestsHasRetryHint rule = new TooManyRequestsHasRetryHint();

        @Test
        void passesWhenTheResponseTellsWhenToRetry() {
            RuleFixture result = paths(rule, """
                    /a:
                      get:
                        responses:
                          '429': {description: Slow down, headers: {Retry-After: {schema: {type: integer}}}}
                    /b:
                      get:
                        responses:
                          '429': {description: Slow down, headers: {X-RateLimit-Reset: {schema: {type: integer}}}}
                    """);

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(2);
        }

        @Test
        void reportsA429WithoutAHint() {
            RuleFixture result = paths(rule, """
                    /a:
                      get:
                        responses:
                          '429': {description: Slow down}
                    """);

            assertThat(result.failingLocations()).containsExactly("/paths/~1a/get");
            assertThat(result.messages()).containsExactly(
                    "The 429 response declares no Retry-After or rate limit header.");
        }

        @Test
        void doesNotApplyWithoutA429() {
            RuleFixture result = paths(rule, """
                    /a:
                      get: {responses: {'200': {description: OK}}}
                    """);

            assertThat(result.applicableTargets()).isZero();
        }
    }
}
