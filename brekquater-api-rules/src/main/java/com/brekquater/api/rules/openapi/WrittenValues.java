// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.JsonPointer;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

/**
 * The values of a document as its author wrote them. swagger-core converts or drops a value of the wrong type while it
 * reads an OpenAPI 3.0 schema, so a check of the value itself cannot rely on the model.
 */
final class WrittenValues {

    /** For a model that is all there is, such as one springdoc built. */
    static final WrittenValues NONE = new WrittenValues(MissingNode.getInstance());

    private final JsonNode document;

    WrittenValues(JsonNode document) {
        this.document = document;
    }

    /** Returns the value at {@code location}; empty when nothing, or null, is written there. */
    Optional<Object> at(JsonPointer location) {
        JsonNode node = document;
        for (String token : location.tokens()) {
            node = node.isArray() ? node.path(index(token)) : node.path(token);
        }
        return node.isMissingNode() || node.isNull()
                ? Optional.empty()
                : Optional.of(JsonValues.MAPPER.treeToValue(node, Object.class));
    }

    static int index(String token) {
        return token.matches("\\d{1,9}") ? Integer.parseInt(token) : -1;
    }
}
