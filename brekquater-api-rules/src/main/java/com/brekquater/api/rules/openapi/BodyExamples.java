// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Says whether a body shows an example: on its media type, on its schema, or on a property of the schema or that
 * property's items. Local {@code $ref}, composition, array items and map values are followed; the properties of nested
 * objects are not.
 */
final class BodyExamples {

    private final LocalRefs refs;

    private final Set<Schema<?>> withLostExample;

    BodyExamples(LocalRefs refs, Set<Schema<?>> withLostExample) {
        this.refs = refs;
        this.withLostExample = withLostExample;
    }

    boolean in(MediaType mediaType) {
        boolean ownExample = mediaType.getExample() != null
                || mediaType.getExamples() != null && !mediaType.getExamples().isEmpty();
        return ownExample || body(mediaType.getSchema(), new HashSet<>());
    }

    // "visited" holds the refs already looked at, so schemas that refer to each other end the walk.
    private boolean body(Object candidate, Set<String> visited) {
        if (!(candidate instanceof Schema<?> schema)) {
            return false;
        }
        if (schema.get$ref() != null) {
            return visited.add(schema.get$ref()) && body(refs.resolve(schema.get$ref()).orElse(null), visited);
        }
        return shows(schema)
                || properties(schema).anyMatch(this::property)
                || parts(schema).anyMatch(part -> body(part, visited));
    }

    private boolean property(Object candidate) {
        if (!(candidate instanceof Schema<?> schema)) {
            return false;
        }
        return showsHereOrBehindItsRef(schema)
                || schema.getItems() != null && showsHereOrBehindItsRef(schema.getItems());
    }

    private boolean showsHereOrBehindItsRef(Schema<?> schema) {
        return shows(schema) || refs.resolve(schema.get$ref()).filter(this::shows).isPresent();
    }

    // An example of the wrong type is still shown; BQ-DOC-009 reports what is wrong with it.
    private boolean shows(Schema<?> schema) {
        return schema.getExample() != null
                || withLostExample.contains(schema)
                || schema.getExamples() != null && !schema.getExamples().isEmpty();
    }

    private static Stream<Object> properties(Schema<?> schema) {
        Map<?, ?> properties = schema.getProperties() == null ? Map.of() : schema.getProperties();
        return properties.values().stream().map(Object.class::cast);
    }

    private static Stream<Object> parts(Schema<?> schema) {
        Stream<Object> composed = Stream.<List<?>>of(schema.getAllOf(), schema.getAnyOf(), schema.getOneOf())
                .filter(Objects::nonNull)
                .flatMap(branches -> branches.stream().map(Object.class::cast));
        Stream<Object> elements = Stream.of(schema.getItems(), schema.getAdditionalProperties())
                .filter(Objects::nonNull)
                .map(Object.class::cast);
        return Stream.concat(composed, elements);
    }
}
