// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BQ-DES-019: a documented success status fits the method. A GET, HEAD or OPTIONS creates nothing, so it does not
 * return {@code 201}; a PUT answers 200, 201, 202 or 204, and a DELETE 200, 202 or 204 (RFC 9110, sections 9.3.4 and
 * 9.3.5). The usual cause is a class-level {@code @ResponseStatus(CREATED)} that applies to every handler.
 */
public final class SuccessStatusFitsMethod extends OperationRule {

    private static final Pattern EXACT_SUCCESS = Pattern.compile("2\\d\\d");
    private static final Set<String> CREATED = Set.of("201");
    private static final Map<HttpMethod, Set<String>> ALLOWED = Map.of(
            HttpMethod.PUT, Set.of("200", "201", "202", "204"),
            HttpMethod.DELETE, Set.of("200", "202", "204"));
    private static final Set<HttpMethod> READS = Set.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.OPTIONS);

    @Override
    public String id() {
        return "BQ-DES-019";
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
        List<String> unfitting = operation.responses().stream()
                .map(ApiResponse::code)
                .filter(code -> EXACT_SUCCESS.matcher(code).matches())
                .filter(code -> !fits(operation.method(), code))
                .toList();
        return unfitting.isEmpty() ? Optional.empty() : Optional.of(explain(operation.method(), unfitting));
    }

    private static boolean fits(HttpMethod method, String code) {
        if (READS.contains(method)) {
            return !CREATED.contains(code);
        }
        return ALLOWED.getOrDefault(method, Set.of(code)).contains(code);
    }

    private static Explanation explain(HttpMethod method, List<String> codes) {
        return new Explanation(
                method + " documents " + String.join(", ", codes) + ", which a " + method + " does not return.",
                "Put @ResponseStatus on the handler instead of the class, and return the status the method really "
                        + "answers with.");
    }
}
