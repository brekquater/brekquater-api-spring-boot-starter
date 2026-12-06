// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * BQ-API-007: an operation documents at least one success or redirect response. An operation that lists only errors
 * tells a client what can go wrong but not what a call returns; it usually means {@code @ApiResponses} replaced the
 * default {@code 200}.
 */
public final class OperationDocumentsSuccessResponse extends OperationRule {

    private static final Pattern SUCCESS_OR_REDIRECT = Pattern.compile("[23](\\d\\d|[xX]{2})");

    private static final Explanation NO_SUCCESS = new Explanation(
            "The operation documents no success or redirect response.",
            "Add @ApiResponse(responseCode = \"200\", useReturnTypeSchema = true) next to the error responses, or "
                    + "the status the handler really returns.");

    @Override
    public String id() {
        return "BQ-API-007";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.DESIGN;
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation) {
        boolean documented = operation.responses().stream()
                .map(ApiResponse::code)
                .anyMatch(code -> SUCCESS_OR_REDIRECT.matcher(code).matches());
        return documented ? Optional.empty() : Optional.of(NO_SUCCESS);
    }
}
