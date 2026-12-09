// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.report;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.OpenApiContext;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The controller method behind each operation of a document. springdoc derives the {@code operationId} from the
 * method name, so a finding that says {@code GET /orders (listOrders)} tells a reader which method to open. When two
 * methods share a name springdoc numbers the second ({@code list_2}); the number is left out, because no method is
 * called that, and the path tells the two apart.
 */
public final class OperationNames {

    /** The names of no document, for a place that cannot be looked up. */
    public static final OperationNames NONE = new OperationNames(Map.of());

    private static final Pattern NUMBERED = Pattern.compile("(.+)_\\d+");

    private final Map<String, String> operationIds;

    private OperationNames(Map<String, String> operationIds) {
        this.operationIds = operationIds;
    }

    /** Returns the names of the operations of a document, leaving out those that declare no {@code operationId}. */
    public static OperationNames of(OpenApiContext document) {
        Map<String, String> operationIds = new HashMap<>();
        for (ApiOperation operation : document.operations()) {
            operation.operationId().ifPresent(id -> operationIds.put(key(operation.method().name(), operation.path()), methodName(id)));
        }
        return new OperationNames(Map.copyOf(operationIds));
    }

    /**
     * Returns the names of the operations of a document, preferring the controller method that a running application
     * says serves an operation over the {@code operationId} the document gives it.
     *
     * @param document the assessed document
     * @param served tells which controller method serves an operation, when the application knows
     */
    public static OperationNames of(OpenApiContext document, Function<ApiOperation, Optional<String>> served) {
        Map<String, String> names = new HashMap<>(of(document).operationIds);
        for (ApiOperation operation : document.operations()) {
            served.apply(operation).ifPresent(name -> names.put(key(operation.method().name(), operation.path()), name));
        }
        return new OperationNames(Map.copyOf(names));
    }

    Optional<String> of(String method, String path) {
        return Optional.ofNullable(operationIds.get(key(method, path)));
    }

    private static String methodName(String operationId) {
        Matcher numbered = NUMBERED.matcher(operationId);
        return numbered.matches() ? numbered.group(1) : operationId;
    }

    private static String key(String method, String path) {
        return method + " " + path;
    }
}
