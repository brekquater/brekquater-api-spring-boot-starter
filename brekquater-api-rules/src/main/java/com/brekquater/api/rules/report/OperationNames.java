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

    private final Map<String, String> names;

    private OperationNames(Map<String, String> names) {
        this.names = names;
    }

    /** Returns the names of the operations of a document, leaving out those that declare no {@code operationId}. */
    public static OperationNames of(OpenApiContext document) {
        return of(document, operation -> Optional.empty());
    }

    /**
     * Returns the names of the operations of a document, preferring what the caller knows of the code.
     *
     * @param document the document
     * @param handlers names the controller method behind an operation when the caller can tell, as
     *     {@code OrdersController#listOrders}; the {@code operationId} names the operations it cannot
     */
    public static OperationNames of(OpenApiContext document, Function<ApiOperation, Optional<String>> handlers) {
        Map<String, String> names = new HashMap<>();
        for (ApiOperation operation : document.operations()) {
            handlers.apply(operation)
                    .or(() -> operation.operationId().map(OperationNames::methodName))
                    .ifPresent(name -> names.put(key(operation.method().name(), operation.path()), name));
        }
        return new OperationNames(Map.copyOf(names));
    }

    Optional<String> of(String method, String path) {
        return Optional.ofNullable(names.get(key(method, path)));
    }

    private static String methodName(String operationId) {
        Matcher numbered = NUMBERED.matcher(operationId);
        return numbered.matches() ? numbered.group(1) : operationId;
    }

    private static String key(String method, String path) {
        return method + " " + path;
    }
}
