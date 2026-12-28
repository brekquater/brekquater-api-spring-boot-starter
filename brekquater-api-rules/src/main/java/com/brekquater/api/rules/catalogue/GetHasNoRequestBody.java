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
 * BQ-DES-002: a GET takes no request body. HTTP gives a GET body no meaning, and proxies, caches and client
 * libraries may drop it.
 */
public final class GetHasNoRequestBody extends SelectedOperationRule {

    private static final Explanation BODY_ON_GET = new Explanation(
            "GET operation declares a request body.",
            "Move the input to query parameters, for example with @ParameterObject, or use POST if the input is "
                    + "too large for a URL.");

    /** Creates the rule. */
    public GetHasNoRequestBody() {
        super("BQ-DES-002", Severity.MAJOR, Category.DESIGN);
    }

    @Override
    boolean appliesTo(ApiOperation operation) {
        return operation.method() == HttpMethod.GET;
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        return operation.hasRequestBody() ? Optional.of(BODY_ON_GET) : Optional.empty();
    }
}
