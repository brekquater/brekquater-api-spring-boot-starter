// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class UncheckedOperationsTest {

    @Test
    void namesTheOperationsOfOpenApi32ThatTheModelCannotHoldByPath() {
        ApiDocument document = read("""
                openapi: 3.2.0
                info: {title: Orders API, version: "1.0.0"}
                paths:
                  /orders:
                    query: {responses: {'200': {description: OK}}}
                    additionalOperations:
                      PURGE: {responses: {'204': {description: Gone}}}
                      COPY: {responses: {'204': {description: Copied}}}
                  /items:
                    query: {responses: {'200': {description: OK}}}
                """);

        assertThat(document.context().document().uncheckedOperations())
                .containsExactly("QUERY /items", "QUERY /orders", "COPY /orders", "PURGE /orders");
    }

    private static ApiDocument read(String yaml) {
        return ApiDocument.read(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }
}
