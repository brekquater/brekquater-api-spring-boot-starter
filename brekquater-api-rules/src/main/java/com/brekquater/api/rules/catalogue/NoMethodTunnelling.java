// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiParameter;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * BQ-DES-020: no operation takes a header or parameter that overrides the HTTP method (tunnelling). Sending the real
 * method keeps caches, proxies and logs truthful, and Bogner et al. measured a worse understanding of APIs that
 * tunnel.
 */
public final class NoMethodTunnelling extends OperationRule {

    private static final Set<String> OVERRIDE_HEADERS =
            Set.of("x-http-method-override", "x-http-method", "x-method-override");
    private static final String OVERRIDE_QUERY = "_method";
    private static final String HEADER = "header";
    private static final String QUERY = "query";

    @Override
    public String id() {
        return "BQ-DES-020";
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
        List<String> tunnelling = operation.parameters().stream()
                .filter(NoMethodTunnelling::overridesMethod)
                .map(ApiParameter::name)
                .toList();
        return tunnelling.isEmpty() ? Optional.empty() : Optional.of(explain(tunnelling));
    }

    private static boolean overridesMethod(ApiParameter parameter) {
        String name = parameter.name().toLowerCase(Locale.ROOT);
        return HEADER.equals(parameter.location()) && OVERRIDE_HEADERS.contains(name)
                || QUERY.equals(parameter.location()) && OVERRIDE_QUERY.equals(name);
    }

    private static Explanation explain(List<String> names) {
        return new Explanation(
                "The operation takes " + String.join(", ", names) + ", which tunnel one method through another.",
                "Map the operation to the method it really is, and do not enable HiddenHttpMethodFilter for the API.");
    }
}
