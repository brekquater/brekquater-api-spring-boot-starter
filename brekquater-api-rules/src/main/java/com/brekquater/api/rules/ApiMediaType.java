// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * One media type of a request or response body, for example {@code application/json}.
 *
 * @param name the media type as written in the document
 * @param pointer the location of the media type in the document
 * @param schema the schema of the body, or empty when the document gives none
 * @param hasExample whether an example is written on the media type, on its schema or on a property of the schema,
 *     with local {@code $ref}, composition and array items followed
 * @param bodyProperties every property the body's schema or any of its branches defines, with local {@code $ref}
 *     followed
 */
public record ApiMediaType(
        String name,
        JsonPointer pointer,
        Optional<ApiSchema> schema,
        boolean hasExample,
        Set<String> bodyProperties,
        Set<String> readOnlyProperties) {

    private static final String PROBLEM_DETAILS_PREFIX = "application/problem+";

    public ApiMediaType {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(pointer, "pointer");
        Objects.requireNonNull(schema, "schema");
        bodyProperties = Set.copyOf(bodyProperties);
        readOnlyProperties = Set.copyOf(readOnlyProperties);
    }

    /** Creates a media type whose body has no read-only property. */
    public ApiMediaType(
            String name,
            JsonPointer pointer,
            Optional<ApiSchema> schema,
            boolean hasExample,
            Set<String> bodyProperties) {
        this(name, pointer, schema, hasExample, bodyProperties, Set.of());
    }

    /** Creates a media type with no example and no known properties. */
    public ApiMediaType(String name, JsonPointer pointer, Optional<ApiSchema> schema) {
        this(name, pointer, schema, false, Set.of());
    }

    /** Returns whether this is an RFC 9457 problem details type, in its JSON or XML form. */
    public boolean isProblemDetails() {
        return name.toLowerCase(Locale.ROOT).startsWith(PROBLEM_DETAILS_PREFIX);
    }
}
