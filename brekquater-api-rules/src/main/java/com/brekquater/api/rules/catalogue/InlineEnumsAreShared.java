// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiLiteral;
import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BQ-DES-022: an enum that appears in several places is a named schema. springdoc writes an enum inline wherever a
 * field uses it, so generators produce one type for each copy and clients cannot pass a value from one to another.
 */
public final class InlineEnumsAreShared extends OpenApiRule<ApiSchemaNode> {

    private static final int NAMED_SCHEMA_TOKENS = 3;
    private static final int MINIMUM_VALUES = 2;

    @Override
    public String id() {
        return "BQ-DES-022";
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
    protected List<ApiSchemaNode> targets(OpenApiContext document) {
        return document.schemas().stream().filter(InlineEnumsAreShared::isInlineEnum).toList();
    }

    @Override
    protected JsonPointer locate(ApiSchemaNode target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiSchemaNode target, OpenApiContext document) {
        Map<Set<ApiLiteral>, Integer> places = new HashMap<>();
        document.schemas().stream()
                .filter(schema -> schema.shape().enumValues().size() >= MINIMUM_VALUES)
                .forEach(schema -> places.merge(valuesOf(schema), 1, Integer::sum));
        int count = places.get(valuesOf(target));
        return count < 2 ? Optional.empty() : Optional.of(explain(target, count));
    }

    private static boolean isInlineEnum(ApiSchemaNode schema) {
        return schema.reference().isEmpty()
                && schema.shape().enumValues().size() >= MINIMUM_VALUES
                && schema.pointer().tokens().size() != NAMED_SCHEMA_TOKENS;
    }

    private static Set<ApiLiteral> valuesOf(ApiSchemaNode schema) {
        return Set.copyOf(schema.shape().enumValues());
    }

    private static Explanation explain(ApiSchemaNode target, int count) {
        String values = target.shape().enumValues().stream().map(ApiLiteral::json).map(InlineEnumsAreShared::unquoted)
                .sorted()
                .collect(Collectors.joining(", "));
        return new Explanation(
                "The enum " + values + " is written inline in " + count + " places.",
                "Make it one named schema: @Schema(enumAsRef = true) on the enum, or set ModelResolver.enumsAsRef "
                        + "to true to do it for every enum.");
    }

    private static String unquoted(String json) {
        return json.length() > 1 && json.startsWith("\"") && json.endsWith("\"")
                ? json.substring(1, json.length() - 1)
                : json;
    }
}
