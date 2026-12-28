// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.Optional;

/**
 * BQ-DES-004: a {@code DELETE} takes no request body. HTTP gives such a body no meaning, and some servers, proxies
 * and clients drop it or refuse the request.
 */
public final class DeleteHasNoRequestBody extends SelectedOperationRule {

    private static final Explanation BODY_ON_DELETE = new Explanation(
            "DELETE operation declares a request body.",
            "Name what to delete in the path or in query parameters, or use POST on an action resource for a batch.");

    /** Creates the rule. */
    public DeleteHasNoRequestBody() {
        super("BQ-DES-004", Severity.MINOR, Category.DESIGN);
    }

    @Override
    boolean appliesTo(ApiOperation operation) {
        return operation.method() == HttpMethod.DELETE;
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        return operation.hasRequestBody() ? Optional.of(BODY_ON_DELETE) : Optional.empty();
    }
}
