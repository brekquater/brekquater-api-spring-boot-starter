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
 * BQ-ERR-007: a documented {@code 429} says when to try again, with {@code Retry-After} or a rate limit header
 * (RFC 6585, section 4). Without it clients guess, and guessing clients retry at once.
 */
public final class TooManyRequestsHasRetryHint extends OpenApiRule<ApiOperation> {

    private static final String TOO_MANY_REQUESTS = "429";
    private static final String RETRY_AFTER = "retry-after";
    private static final String RATE_LIMIT_PREFIX = "ratelimit";
    private static final String LEGACY_RATE_LIMIT_PREFIX = "x-ratelimit-";

    private static final Explanation NO_HINT = new Explanation(
            "The 429 response declares no Retry-After or rate limit header.",
            "Add the header to the response: @ApiResponse(responseCode = \"429\", headers = @Header(name = "
                    + "\"Retry-After\", schema = @Schema(type = \"integer\"))), and send it from the handler.");

    @Override
    public String id() {
        return "BQ-ERR-007";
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
    protected List<ApiOperation> targets(OpenApiContext document) {
        return document.operations().stream().filter(operation -> tooManyRequests(operation).isPresent()).toList();
    }

    @Override
    protected JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        boolean hinted = tooManyRequests(operation).orElseThrow().headers().stream().anyMatch(this::tellsWhenToRetry);
        return hinted ? Optional.empty() : Optional.of(NO_HINT);
    }

    private Optional<ApiResponse> tooManyRequests(ApiOperation operation) {
        return operation.responses().stream().filter(response -> TOO_MANY_REQUESTS.equals(response.code())).findFirst();
    }

    private boolean tellsWhenToRetry(String header) {
        return RETRY_AFTER.equals(header)
                || header.startsWith(RATE_LIMIT_PREFIX)
                || header.startsWith(LEGACY_RATE_LIMIT_PREFIX);
    }
}
