// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.media.Schema;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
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

    /**
     * Returns the operations of OpenAPI 3.2 that the model cannot hold, ordered by path.
     *
     * <p>ponytail: a path item behind a {@code $ref} is not followed; do that when rules check such operations.
     */
    List<String> uncheckedOperations() {
        return document.path("paths").properties().stream()
                .sorted(Map.Entry.comparingByKey())
                .flatMap(path -> uncheckedMethods(path.getValue()).map(method -> method + " " + path.getKey()))
                .toList();
    }

    private static Stream<String> uncheckedMethods(JsonNode pathItem) {
        Stream<String> query = pathItem.has("query") ? Stream.of("QUERY") : Stream.empty();
        return Stream.concat(query, pathItem.path("additionalOperations").propertyNames().stream().sorted());
    }

    /** Returns, by identity, the schemas whose written example the model lost. */
    Set<Schema<?>> schemasWithLostExample(List<SchemaIndex.Visit> visits) {
        Set<Schema<?>> lost = Collections.newSetFromMap(new IdentityHashMap<>());
        visits.stream()
                .filter(visit -> visit.schema().getExample() == null)
                .filter(visit -> at(visit.pointer().append("example")).isPresent())
                .forEach(visit -> lost.add(visit.schema()));
        return Collections.unmodifiableSet(lost);
    }

    static int index(String token) {
        return token.matches("\\d{1,9}") ? Integer.parseInt(token) : -1;
    }
}
