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
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * BQ-NAM-011: the names under {@code components.schemas} are plain identifiers. A dot or a hyphen comes from a
 * fully qualified class name or a hand-written name, and generators turn it into an odd or invalid type name.
 */
public final class SchemaNamesAreIdentifiers extends OpenApiRule<ApiSchemaNode> {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final int NAMED_SCHEMA_TOKENS = 3;

    @Override
    public String id() {
        return "BQ-NAM-011";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.NAMING;
    }

    @Override
    protected List<ApiSchemaNode> targets(OpenApiContext document) {
        return document.schemas().stream().filter(SchemaNamesAreIdentifiers::isNamedSchema).toList();
    }

    @Override
    protected JsonPointer locate(ApiSchemaNode target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiSchemaNode target, OpenApiContext document) {
        String name = nameOf(target);
        return IDENTIFIER.matcher(name).matches() ? Optional.empty() : Optional.of(explain(name));
    }

    private static boolean isNamedSchema(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        return tokens.size() == NAMED_SCHEMA_TOKENS && tokens.get(0).equals("components") && tokens.get(1).equals("schemas");
    }

    private static String nameOf(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        return tokens.get(NAMED_SCHEMA_TOKENS - 1);
    }

    private static Explanation explain(String name) {
        return new Explanation(
                "The schema name " + name + " is not a plain identifier.",
                "Name the schema with @Schema(name = \"Order\"), or turn off springdoc.use-fqn so class names "
                        + "are not qualified with their package.");
    }
}
