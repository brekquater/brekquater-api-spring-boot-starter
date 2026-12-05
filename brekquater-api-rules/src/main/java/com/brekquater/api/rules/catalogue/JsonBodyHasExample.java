// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.ApiSchema;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * BQ-DOC-007: a JSON body shows what it looks like. An example on the media type, on the schema or on a property of
 * the schema counts. Only presence is checked; whether an example fits its schema is another rule's concern.
 *
 * <p>A body that is a bare string is not checked: springdoc documents text and file downloads that way. Neither is a
 * problem details body: RFC 9457 already fixes its shape, and Spring's {@code ProblemDetail} cannot be annotated.
 */
public final class JsonBodyHasExample extends OpenApiRule<ApiMediaType> {

    private static final String STRING = "string";
    private static final String PROBLEM_DETAILS = "application/problem+json";

    private static final Explanation NO_EXAMPLE = new Explanation(
            "JSON body shows no example.",
            "Add @Schema(example = \"...\") to fields of the body class, or an @ExampleObject to its @Content.");

    @Override
    public String id() {
        return "BQ-DOC-007";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.DOCUMENTATION;
    }

    @Override
    protected List<ApiMediaType> targets(OpenApiContext document) {
        return Stream.concat(
                        DocumentTargets.requestMediaTypes(document).stream(),
                        DocumentTargets.responseMediaTypes(document).stream())
                .filter(DocumentTargets::isJson)
                .filter(JsonBodyHasExample::isNotProblemDetails)
                .filter(mediaType -> mediaType.schema().filter(JsonBodyHasExample::isNotBareString).isPresent())
                .toList();
    }

    private static boolean isNotProblemDetails(ApiMediaType mediaType) {
        return !mediaType.name().toLowerCase(Locale.ROOT).startsWith(PROBLEM_DETAILS);
    }

    private static boolean isNotBareString(ApiSchema schema) {
        return !schema.types().contains(STRING);
    }

    @Override
    protected JsonPointer locate(ApiMediaType mediaType) {
        return mediaType.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiMediaType mediaType, OpenApiContext document) {
        return mediaType.hasExample() ? Optional.empty() : Optional.of(NO_EXAMPLE);
    }
}
