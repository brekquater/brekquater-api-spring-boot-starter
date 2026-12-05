// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.Set;

/**
 * BQ-ERR-005: an operation on a path with a parameter documents {@code 404}, because the thing it names may not
 * exist. A {@code 4XX} range or {@code default} response counts.
 */
public final class PathParameterOperationDocuments404 extends DocumentedStatusRule {

    private static final Explanation MISSING = new Explanation(
            "Operation with a path parameter documents no 404 response.",
            "Handle the not-found exception in a @RestControllerAdvice method annotated with @ResponseStatus. "
                    + "If you add @ApiResponse(responseCode = \"404\") instead, keep the success status with @ResponseStatus.");

    private static final String PARAMETER_START = "{";

    /** Creates the rule. */
    public PathParameterOperationDocuments404() {
        super(Set.of("404", "4XX", "default"), MISSING);
    }

    @Override
    public String id() {
        return "BQ-ERR-005";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.ERRORS;
    }

    @Override
    boolean appliesTo(ApiOperation operation, OpenApiContext document) {
        return operation.path().contains(PARAMETER_START);
    }
}
