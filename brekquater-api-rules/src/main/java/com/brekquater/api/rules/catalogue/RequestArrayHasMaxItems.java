// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;

/** BQ-SEC-007: a list a client sends has a limit, so that one request cannot make the server work without end. */
public final class RequestArrayHasMaxItems extends RequestLimitRule {

    private static final String ARRAY = "array";

    private static final Explanation UNLIMITED = new Explanation(
            "Request accepts a list of any length.",
            "Limit it with @Size(max = ...) on the field or parameter, and validate the request with @Valid.");

    /** Creates the rule. */
    public RequestArrayHasMaxItems() {
        super(UNLIMITED);
    }

    @Override
    public String id() {
        return "BQ-SEC-007";
    }

    @Override
    boolean needsLimit(ApiSchemaNode schema, OpenApiContext document) {
        return schema.shape().types().contains(ARRAY);
    }

    @Override
    boolean isLimited(ApiSchemaNode schema) {
        return schema.shape().maxItems().isPresent();
    }
}
