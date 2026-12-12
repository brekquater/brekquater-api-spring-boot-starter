// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;

/**
 * BQ-DES-024: a {@code POST} that answers {@code 201} says where the new resource is, in a {@code Location} header
 * (RFC 9110, section 15.3.2). Without it the client must guess the address from the body.
 */
public final class CreatedResponseHasLocation extends OpenApiRule<ApiOperation> {

    private static final String CREATED = "201";
    private static final String LOCATION = "location";

    private static final Explanation NO_LOCATION = new Explanation(
            "The 201 response declares no Location header.",
            "Return ResponseEntity.created(uri) and document it: @ApiResponse(responseCode = \"201\", headers = "
                    + "@Header(name = \"Location\", schema = @Schema(type = \"string\"))).");

    @Override
    public String id() {
        return "BQ-DES-024";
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
    protected List<ApiOperation> targets(OpenApiContext document) {
        return document.operations().stream()
                .filter(operation -> operation.method() == HttpMethod.POST)
                .filter(operation -> operation.responses().stream().anyMatch(response -> CREATED.equals(response.code())))
                .toList();
    }

    @Override
    protected JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        boolean located = operation.responses().stream()
                .filter(response -> CREATED.equals(response.code()))
                .anyMatch(response -> response.headers().contains(LOCATION));
        return located ? Optional.empty() : Optional.of(NO_LOCATION);
    }
}
