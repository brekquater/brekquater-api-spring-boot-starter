// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.ApiSchemaShape;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;

/**
 * BQ-SEC-008: a string a client sends has a longest length. A string with a list of allowed values, a constant or a
 * {@code format} is not asked for one, because those already say what is accepted.
 */
public final class RequestStringHasMaxLength extends RequestLimitRule {

    private static final String STRING = "string";

    private static final Explanation UNLIMITED = new Explanation(
            "Request accepts a string of any length.",
            "Limit it with @Size(max = ...) on the field or parameter, or on the element type for the strings of a "
                    + "list, as in List<@Size(max = 50) String>. Validate the request with @Valid. A value that is a string "
                    + "only in the document, such as a LocalTime, takes @Schema(maxLength = ...) instead.");

    /** Creates the rule. */
    public RequestStringHasMaxLength() {
        super(UNLIMITED);
    }

    @Override
    public String id() {
        return "BQ-SEC-008";
    }

    @Override
    boolean needsLimit(ApiSchemaNode schema, OpenApiContext document) {
        ApiSchemaShape shape = schema.shape();
        return shape.types().contains(STRING) && shape.enumValues().isEmpty() && shape.format().isEmpty();
    }

    @Override
    boolean isLimited(ApiSchemaNode schema) {
        return schema.shape().maxLength().isPresent();
    }
}
