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
 * BQ-ERR-004: an operation that takes input documents how it rejects bad input: {@code 400}, {@code 422}, a
 * {@code 4XX} range or {@code default}.
 */
public final class OperationWithInputDocuments400 extends DocumentedStatusRule {

    private static final Explanation MISSING = new Explanation(
            "Operation takes input but documents no 400 or 422 response.",
            "Handle validation failures in a @RestControllerAdvice method annotated with @ResponseStatus. "
                    + "If you add @ApiResponse(responseCode = \"400\") instead, keep the success status with @ResponseStatus.");

    /** Creates the rule. */
    public OperationWithInputDocuments400() {
        super(Set.of("400", "422", "4XX", "default"), MISSING);
    }

    @Override
    public String id() {
        return "BQ-ERR-004";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.ERRORS;
    }

    @Override
    boolean appliesTo(ApiOperation operation, OpenApiContext document) {
        return !operation.parameters().isEmpty() || operation.hasRequestBody();
    }
}
