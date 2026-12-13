// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BQ-DES-027: what a success response holds is described all the way down. A map with any value, a list of anything or
 * a reference to an empty schema, such as Jackson's {@code JsonNode}, tells a client nothing. It is often meant, so the
 * finding is listed and not scored. A property that is itself empty is left to BQ-DES-014.
 */
public final class ResponseContentIsDescribed extends DeclaredRule<ApiSchemaNode> {

    private static final Set<String> CONTAINERS = Set.of("items", "additionalProperties");

    private static final Explanation ANYTHING = new Explanation(
            "A success response holds a value that can be anything.",
            "Give it a type of its own, such as a record instead of Object or JsonNode, or Map<String, String> instead "
                    + "of Map<String, Object>. If any value is meant, say so in the description and leave it.");

    /** Creates the rule. */
    public ResponseContentIsDescribed() {
        super("BQ-DES-027", Severity.INFO, Category.DESIGN);
    }

    @Override
    protected List<ApiSchemaNode> targets(OpenApiContext document) {
        return ReachableSchemas.inSuccessResponses(document);
    }

    @Override
    protected JsonPointer locate(ApiSchemaNode schema) {
        return schema.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiSchemaNode schema, OpenApiContext document) {
        boolean anything = schema.referencedSchemaName()
                .map(name -> emptySchemas(document).contains(name))
                .orElseGet(() -> !schema.shape().describesValue() && isInContainer(schema));
        return anything ? Optional.of(ANYTHING) : Optional.empty();
    }

    private static boolean isInContainer(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        return schema.propertyName().isEmpty() && CONTAINERS.contains(tokens.get(tokens.size() - 1));
    }

    // ponytail: recomputed for each reference; cache it per document if large documents get slow.
    private static Set<String> emptySchemas(OpenApiContext document) {
        return document.schemas().stream()
                .filter(schema -> isNamed(schema) && !schema.shape().describesValue())
                .map(schema -> schema.pointer().tokens().get(2))
                .collect(Collectors.toSet());
    }

    private static boolean isNamed(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        return tokens.size() == 3 && tokens.get(0).equals("components") && tokens.get(1).equals("schemas");
    }
}
