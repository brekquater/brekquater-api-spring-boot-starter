// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BQ-ERR-008: every response key is {@code default}, a range such as {@code 4XX}, or a status code registered with
 * IANA. A made-up code such as {@code 299} cannot be understood by clients, proxies or generated code.
 */
public final class ResponseCodeIsRegistered extends OperationRule {

    private static final Pattern RANGE = Pattern.compile("[1-5][xX]{2}");
    private static final String DEFAULT = "default";

    // The assigned codes of the IANA HTTP Status Code Registry, read on 2026-12-06. 306 and 418 are listed there as
    // unused, so they are not here.
    private static final Set<String> REGISTERED = Set.of(
            "100", "101", "102", "103", "104",
            "200", "201", "202", "203", "204", "205", "206", "207", "208", "226",
            "300", "301", "302", "303", "304", "305", "307", "308",
            "400", "401", "402", "403", "404", "405", "406", "407", "408", "409", "410", "411", "412", "413", "414",
            "415", "416", "417", "421", "422", "423", "424", "425", "426", "428", "429", "431", "451",
            "500", "501", "502", "503", "504", "505", "506", "507", "508", "510", "511");

    @Override
    public String id() {
        return "BQ-ERR-008";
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
    protected Optional<Explanation> check(ApiOperation operation) {
        List<String> unknown = operation.responses().stream()
                .map(ApiResponse::code)
                .filter(code -> !isKnown(code))
                .toList();
        return unknown.isEmpty() ? Optional.empty() : Optional.of(explain(unknown));
    }

    private static boolean isKnown(String code) {
        return DEFAULT.equals(code) || RANGE.matcher(code).matches() || REGISTERED.contains(code);
    }

    private static Explanation explain(List<String> codes) {
        String noun = codes.size() == 1 ? "code " + codes.get(0) + " is not a registered HTTP status code."
                : "codes " + String.join(", ", codes) + " are not registered HTTP status codes.";
        return new Explanation(
                "The response " + noun,
                "Use a registered status code, or a range such as 4XX when several codes share one answer.");
    }
}
