// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.report;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.OpenApiContext;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The {@code operationId} of each operation of a document. springdoc derives it from the name of the controller
 * method, so a finding that says {@code GET /orders (listOrders)} tells a reader which method to open.
 */
public final class OperationNames {

    /** The names of no document, for a place that cannot be looked up. */
    public static final OperationNames NONE = new OperationNames(Map.of());

    private final Map<String, String> operationIds;

    private OperationNames(Map<String, String> operationIds) {
        this.operationIds = operationIds;
    }

    /** Returns the names of the operations of a document, leaving out those that declare no {@code operationId}. */
    public static OperationNames of(OpenApiContext document) {
        Map<String, String> operationIds = new HashMap<>();
        for (ApiOperation operation : document.operations()) {
            operation.operationId().ifPresent(id -> operationIds.put(key(operation.method().name(), operation.path()), id));
        }
        return new OperationNames(Map.copyOf(operationIds));
    }

    Optional<String> of(String method, String path) {
        return Optional.ofNullable(operationIds.get(key(method, path)));
    }

    private static String key(String method, String path) {
        return method + " " + path;
    }
}
