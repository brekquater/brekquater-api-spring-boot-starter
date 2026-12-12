// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.List;
import java.util.Objects;

/**
 * Identifying facts about the assessed OpenAPI document. A value the document does not state is an empty string.
 *
 * @param openApiVersion the specification version the document declares, for example {@code 3.1.0}
 * @param title the API title from {@code info}
 * @param version the API version from {@code info}
 * @param operationCount how many operations the document declares that rules check
 * @param uncheckedOperations the operations no rule checks, such as {@code QUERY /orders}: those written as
 *     {@code query} or under {@code additionalOperations}, which OpenAPI 3.2 added
 */
public record DocumentSummary(
        String openApiVersion, String title, String version, int operationCount, List<String> uncheckedOperations) {

    public DocumentSummary {
        Objects.requireNonNull(openApiVersion, "openApiVersion");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(version, "version");
        uncheckedOperations = List.copyOf(uncheckedOperations);
    }

    /** Creates a summary of a document whose every operation is checked. */
    public DocumentSummary(String openApiVersion, String title, String version, int operationCount) {
        this(openApiVersion, title, version, operationCount, List.of());
    }
}
