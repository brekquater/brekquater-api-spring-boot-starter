// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.ApiSchema;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BQ-DES-023: a JSON success response is an object. A top-level array cannot grow a field for a total or a next
 * link without breaking clients (Zalando 110). Only a schema written in place is read; a reference is not
 * followed. A body offered as {@code *}/{@code *} is checked for arrays only, because it may be plain text.
 */
public final class JsonSuccessIsObject extends OperationRule {

    private static final Pattern EXACT_SUCCESS = Pattern.compile("2\\d\\d");
    private static final Set<String> ANY_TYPE = Set.of("*/*", "application/*");
    private static final String ARRAY = "array";
    private static final String OBJECT = "object";

    @Override
    public String id() {
        return "BQ-DES-023";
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
        List<String> codes = operation.responses().stream()
                .filter(response -> EXACT_SUCCESS.matcher(response.code()).matches())
                .filter(JsonSuccessIsObject::isNotAnObject)
                .map(ApiResponse::code)
                .toList();
        return codes.isEmpty() ? Optional.empty() : Optional.of(explain(codes));
    }

    private static boolean isNotAnObject(ApiResponse response) {
        return response.content().stream().anyMatch(JsonSuccessIsObject::isNotAnObject);
    }

    private static boolean isNotAnObject(ApiMediaType media) {
        Optional<ApiSchema> schema = media.schema().filter(inPlace -> !inPlace.reference());
        if (schema.isEmpty() || schema.get().types().isEmpty() || schema.get().types().contains(OBJECT)) {
            return false;
        }
        String name = media.name().toLowerCase(Locale.ROOT);
        return ANY_TYPE.contains(name) ? schema.get().types().contains(ARRAY) : name.contains("json");
    }

    private static Explanation explain(List<String> codes) {
        return new Explanation(
                "The " + String.join(", ", codes) + " response is a JSON array or value at the top level, "
                        + "not an object.",
                "Return a record that holds the list, for example record OrderPage(List<Order> items), or "
                        + "Spring Data's PagedModel.");
    }
}
