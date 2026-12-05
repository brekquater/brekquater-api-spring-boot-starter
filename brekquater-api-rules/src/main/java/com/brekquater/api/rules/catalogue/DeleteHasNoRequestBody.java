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
 * BQ-DES-004: a {@code DELETE} takes no request body. HTTP gives such a body no meaning, and some servers, proxies
 * and clients drop it or refuse the request.
 */
public final class DeleteHasNoRequestBody extends OpenApiRule<ApiOperation> {

    private static final Explanation BODY_ON_DELETE = new Explanation(
            "DELETE operation declares a request body.",
            "Name what to delete in the path or in query parameters, or use POST on an action resource for a batch.");

    @Override
    public String id() {
        return "BQ-DES-004";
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
        return document.operations().stream().filter(operation -> operation.method() == HttpMethod.DELETE).toList();
    }

    @Override
    protected JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        return operation.hasRequestBody() ? Optional.of(BODY_ON_DELETE) : Optional.empty();
    }
}
