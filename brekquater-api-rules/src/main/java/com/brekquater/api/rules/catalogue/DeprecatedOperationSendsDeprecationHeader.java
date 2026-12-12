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
 * BQ-DOC-015: a deprecated operation documents the {@code Deprecation} response header (RFC 9745), so that a client
 * learns of the deprecation at run time and not only from the documentation.
 */
public final class DeprecatedOperationSendsDeprecationHeader extends OpenApiRule<ApiOperation> {

    private static final String DEPRECATION = "deprecation";

    private static final Explanation SILENT = new Explanation(
            "The deprecated operation documents no Deprecation response header.",
            "Send the header and document it on the success response: @ApiResponse(responseCode = \"200\", headers = "
                    + "@Header(name = \"Deprecation\", schema = @Schema(type = \"string\"))).");

    @Override
    public String id() {
        return "BQ-DOC-015";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.DOCUMENTATION;
    }

    @Override
    protected List<ApiOperation> targets(OpenApiContext document) {
        return document.operations().stream().filter(ApiOperation::deprecated).toList();
    }

    @Override
    protected JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        boolean announced = operation.responses().stream()
                .filter(ApiResponse::isSuccess)
                .anyMatch(response -> response.headers().contains(DEPRECATION));
        return announced ? Optional.empty() : Optional.of(SILENT);
    }
}
