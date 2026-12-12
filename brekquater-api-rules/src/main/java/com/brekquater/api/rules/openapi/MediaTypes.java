// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.ApiSchemaProperties;
import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/** Turns the {@code content} of a request body or a response into {@link ApiMediaType} views, ordered by name. */
final class MediaTypes {

    private final SchemaShapes shapes;
    private final BodyExamples examples;

    MediaTypes(LocalRefs refs, Set<Schema<?>> withLostExample) {
        this.shapes = new SchemaShapes(refs);
        this.examples = new BodyExamples(refs, withLostExample);
    }

    List<ApiMediaType> of(Content content, JsonPointer pointer) {
        Map<String, MediaType> mediaTypes = Optional.<Map<String, MediaType>>ofNullable(content).orElse(Map.of());
        return new TreeMap<>(mediaTypes)
                .entrySet().stream()
                .map(entry -> mediaType(entry.getKey(), entry.getValue(), pointer.append(entry.getKey())))
                .toList();
    }

    private ApiMediaType mediaType(String name, MediaType declared, JsonPointer pointer) {
        Optional<MediaType> mediaType = Optional.ofNullable(declared);
        Optional<Schema<?>> schema = mediaType.map(MediaType::getSchema);
        Optional<ApiSchemaProperties> properties = schema.map(present -> shapes.of(present).properties());
        return new ApiMediaType(
                name,
                pointer,
                schema.map(SchemaFacts::of),
                mediaType.filter(examples::in).isPresent(),
                properties.map(ApiSchemaProperties::defined).orElse(Set.of()),
                properties.map(ApiSchemaProperties::readOnly).orElse(Set.of()));
    }
}
