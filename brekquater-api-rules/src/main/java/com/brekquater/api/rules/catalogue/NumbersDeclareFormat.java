// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * BQ-DES-021: an {@code integer} or {@code number} schema declares a {@code format} such as {@code int64} or
 * {@code decimal}. Without it a client cannot tell a 32-bit from a 64-bit integer, or a decimal from a double, and
 * picks a type that loses digits. Reported once for each named schema, parameter or operation that holds numbers,
 * so a class with many numbers is one finding.
 */
public final class NumbersDeclareFormat extends OpenApiRule<NumbersDeclareFormat.Holder> {

    private static final Set<String> NUMBER_TYPES = Set.of("integer", "number");
    private static final int HOLDER_TOKENS = 3;

    /** The pointer of a schema, operation or parameter, and the names of its numbers that declare no format. */
    record Holder(JsonPointer pointer, List<String> names) {}

    @Override
    public String id() {
        return "BQ-DES-021";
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
    protected List<Holder> targets(OpenApiContext document) {
        Map<JsonPointer, List<String>> byHolder = new LinkedHashMap<>();
        document.schemas().stream()
                .filter(NumbersDeclareFormat::isNumberWithoutFormat)
                .forEach(schema -> byHolder
                        .computeIfAbsent(holder(schema), key -> new ArrayList<>())
                        .add(nameOf(schema)));
        return byHolder.entrySet().stream().map(entry -> new Holder(entry.getKey(), entry.getValue())).toList();
    }

    @Override
    protected JsonPointer locate(Holder target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(Holder target, OpenApiContext document) {
        return Optional.of(new Explanation(
                "These numbers declare no format: " + String.join(", ", target.names()) + ".",
                "Declare it on the field: @Schema(format = \"int64\") for a long, or @Schema(format = \"decimal\") "
                        + "for a BigDecimal. A customizer can set it once for every field of a type."));
    }

    private static boolean isNumberWithoutFormat(ApiSchemaNode schema) {
        return schema.reference().isEmpty()
                && schema.shape().format().isEmpty()
                && schema.shape().types().stream().anyMatch(NUMBER_TYPES::contains);
    }

    private static JsonPointer holder(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        JsonPointer holder = JsonPointer.root();
        for (String token : tokens.subList(0, Math.min(HOLDER_TOKENS, tokens.size()))) {
            holder = holder.append(token);
        }
        return holder;
    }

    private static String nameOf(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        return schema.propertyName().orElse(tokens.get(tokens.size() - 1));
    }
}
