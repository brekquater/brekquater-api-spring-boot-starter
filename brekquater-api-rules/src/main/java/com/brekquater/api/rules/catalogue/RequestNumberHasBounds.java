// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiParameter;
import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BQ-SEC-022: a number a client sends has a smallest and a largest value, so that no request can ask for a negative
 * or an absurd quantity. A path parameter is left out: it names a resource, and one that does not exist gets 404.
 */
public final class RequestNumberHasBounds extends RequestLimitRule {

    private static final Set<String> NUMERIC = Set.of("integer", "number");
    private static final String SCHEMA = "schema";

    private static final Explanation UNBOUNDED = new Explanation(
            "Request accepts a number without both a minimum and a maximum.",
            "Limit it with @Min(...) and @Max(...) on the field or parameter, and validate the request with @Valid.");

    /** Creates the rule. */
    public RequestNumberHasBounds() {
        super(UNBOUNDED);
    }

    @Override
    public String id() {
        return "BQ-SEC-022";
    }

    @Override
    boolean needsLimit(ApiSchemaNode schema, OpenApiContext document) {
        return schema.shape().types().stream().anyMatch(NUMERIC::contains)
                && schema.shape().enumValues().isEmpty()
                && !pathParameterSchemas(document).contains(schema.pointer().toString());
    }

    // ponytail: recomputed for each number; cache it per document if large documents get slow.
    private static Set<String> pathParameterSchemas(OpenApiContext document) {
        return document.operations().stream()
                .flatMap(operation -> operation.parameters().stream())
                .filter(ApiParameter::inPath)
                .map(parameter -> parameter.pointer().append(SCHEMA).toString())
                .collect(Collectors.toSet());
    }

    @Override
    boolean isLimited(ApiSchemaNode schema) {
        return schema.shape().boundedBelow() && schema.shape().boundedAbove();
    }
}
