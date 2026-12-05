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
        String name, JsonPointer pointer, Optional<ApiSchema> schema, boolean hasExample, Set<String> bodyProperties) {

    private static final String PROBLEM_DETAILS_PREFIX = "application/problem+";
    private static final String JSON = "json";
    private static final String ANY_TYPE = "*/*";

    public ApiMediaType {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(pointer, "pointer");
        Objects.requireNonNull(schema, "schema");
        bodyProperties = Set.copyOf(bodyProperties);
    }

    /** Creates a media type with no example and no known properties. */
    public ApiMediaType(String name, JsonPointer pointer, Optional<ApiSchema> schema) {
        this(name, pointer, schema, false, Set.of());
    }

    /**
     * Returns whether the body is JSON. springdoc writes {@code *}{@code /*} for a body whose type the controller
     * does not name, and such a body is JSON in Spring.
     */
    public boolean isJson() {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains(JSON) || lower.equals(ANY_TYPE);
    }

    /** Returns whether this is an RFC 9457 problem details type, in its JSON or XML form. */
    public boolean isProblemDetails() {
        return name.toLowerCase(Locale.ROOT).startsWith(PROBLEM_DETAILS_PREFIX);
    }
}
