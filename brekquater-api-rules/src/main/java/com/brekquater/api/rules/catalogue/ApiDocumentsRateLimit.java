// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;

/**
 * BQ-SEC-009: the API says somewhere that it limits request rates, by documenting {@code 429} on at least one
 * operation. The document as a whole is the one target.
 */
public final class ApiDocumentsRateLimit extends OpenApiRule<List<ApiOperation>> {

    private static final String TOO_MANY_REQUESTS = "429";

    private static final Explanation NO_RATE_LIMIT = new Explanation(
            "No operation documents 429 Too Many Requests.",
            "Limit request rates, for example in the gateway, and add the 429 response with an OpenApiCustomizer "
                    + "or a @RestControllerAdvice method annotated with @ResponseStatus.");

    @Override
    public String id() {
        return "BQ-SEC-009";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.SECURITY;
    }

    @Override
    protected List<List<ApiOperation>> targets(OpenApiContext document) {
        return document.operations().isEmpty() ? List.of() : List.of(document.operations());
    }

    @Override
    protected JsonPointer locate(List<ApiOperation> operations) {
        return JsonPointer.root().append("paths");
    }

    @Override
    protected Optional<Explanation> check(List<ApiOperation> operations, OpenApiContext document) {
        boolean documented = operations.stream()
                .flatMap(operation -> operation.responses().stream())
                .map(ApiResponse::code)
                .anyMatch(TOO_MANY_REQUESTS::equals);
        return documented ? Optional.empty() : Optional.of(NO_RATE_LIMIT);
    }
}
