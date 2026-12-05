// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import io.swagger.v3.oas.models.media.Schema;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Removes the {@code enum} values that swagger-core cannot read as their schema's type, such as text for an integer.
 * One such value would otherwise make the whole document unreadable. swagger-core itself is asked about each value, so
 * there is no second list of types to keep in step with it.
 */
final class UnreadableEnums {

    private static final String ENUM = "enum";

    private final ObjectMapper mapper;

    UnreadableEnums(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** Returns a copy of {@code document} without those values. */
    JsonNode removedFrom(JsonNode document) {
        JsonNode copy = document.deepCopy();
        prune(copy);
        return copy;
    }

    private void prune(JsonNode node) {
        if (node instanceof ObjectNode schema && schema.path(ENUM) instanceof ArrayNode values) {
            values.removeIf(value -> !isReadable(schema, value));
            if (values.isEmpty()) {
                schema.remove(ENUM);
            }
        }
        node.forEach(this::prune);
    }

    private boolean isReadable(ObjectNode schema, JsonNode value) {
        ObjectNode probe = mapper.createObjectNode();
        schema.optional("type").ifPresent(type -> probe.set("type", type));
        schema.optional("format").ifPresent(format -> probe.set("format", format));
        probe.putArray(ENUM).add(value);
        try {
            mapper.treeToValue(probe, Schema.class);
            return true;
        } catch (JacksonException unreadable) {
            return false;
        }
    }
}
