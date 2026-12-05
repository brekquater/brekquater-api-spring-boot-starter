// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CreationAndDeletionRulesTest {

    private static final String SPEC = """
            openapi: 3.1.0
            info: {title: Orders API, version: "1.0"}
            paths:
            """;

    @Nested
    class CollectionPostDocuments201Test {

        private final CollectionPostDocuments201 rule = new CollectionPostDocuments201();

        @Test
        void passesACollectionPostThatCreatesOrAccepts() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {post: {responses: {'201': {description: Created}}}}
                    /orders/{id}: {get: {responses: {'200': {description: OK}}}}
                    /jobs: {post: {responses: {'202': {description: Accepted}}}}
                    /jobs/{id}: {get: {responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(2);
        }

        @Test
        void reportsACollectionPostThatDocumentsOnly200() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {post: {responses: {'200': {description: OK}}}}
                    /orders/{id}: {get: {responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/post");
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void skipsActionsAndPostsOnOneItem() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /login: {post: {responses: {'200': {description: OK}}}}
                    /orders/{id}: {post: {responses: {'200': {description: OK}}}}
                    /orders/{id}/cancel: {post: {responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(0);
        }
    }

    @Nested
    class DeleteHasNoRequestBodyTest {

        private final DeleteHasNoRequestBody rule = new DeleteHasNoRequestBody();

        @Test
        void passesADeleteWithoutABody() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders/{id}: {delete: {responses: {'204': {description: Gone}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void reportsADeleteWithABody() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {delete: {requestBody: {content: {application/json: {}}}, responses: {'204': {description: Gone}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).containsExactly("/paths/~1orders/delete");
            assertThat(result.applicableTargets()).isEqualTo(1);
        }

        @Test
        void skipsOtherMethods() {
            RuleFixture result = RuleFixture.evaluate(rule, SPEC + """
                    /orders: {post: {requestBody: {content: {application/json: {}}}, responses: {'200': {description: OK}}}}
                    """.indent(2));

            assertThat(result.failingLocations()).isEmpty();
            assertThat(result.applicableTargets()).isEqualTo(0);
        }
    }
}
