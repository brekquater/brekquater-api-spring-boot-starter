// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BQ-ERR-006: a success body carries data, not an error flag. A field such as {@code errorCode} or {@code success}
 * in a {@code 2xx} body suggests failures are sent as successes, which clients and monitoring cannot see. This is a
 * heuristic on the names of the body's own fields.
 *
 * <p>A response shared through {@code components.responses} is not checked, because the document lists its schema
 * only where it is shared; it is not counted as passing either.
 */
public final class SuccessBodyHasNoErrorFields extends OpenApiRule<ApiMediaType> {

    private static final String ANY_TYPE = "*/*";

    // Compared without case and separators, so "errorCode", "error_code" and "error-code" all match.
    private static final Set<String> ERROR_FIELDS = Set.of("error", "errorcode", "errormessage", "success");

    private static final Explanation ERROR_IN_SUCCESS = new Explanation(
            "Success response body has a field that reports an error.",
            "Send failures with a 4xx or 5xx status and an RFC 9457 ProblemDetail, and keep success bodies to data.");

    @Override
    public String id() {
        return "BQ-ERR-006";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.ERRORS;
    }

    @Override
    protected List<ApiMediaType> targets(OpenApiContext document) {
        Set<JsonPointer> listed = document.schemas().stream().map(ApiSchemaNode::pointer).collect(Collectors.toSet());
        return DocumentTargets.responses(document).stream()
                .filter(ApiResponse::isSuccess)
                .flatMap(response -> response.content().stream())
                .filter(SuccessBodyHasNoErrorFields::isJson)
                .filter(mediaType -> listed.contains(locate(mediaType)))
                .toList();
    }

    @Override
    protected JsonPointer locate(ApiMediaType mediaType) {
        return mediaType.pointer().append("schema");
    }

    @Override
    protected Optional<Explanation> check(ApiMediaType mediaType, OpenApiContext document) {
        boolean reportsErrors = document.schemas().stream()
                .filter(schema -> schema.pointer().equals(locate(mediaType)))
                .anyMatch(SuccessBodyHasNoErrorFields::hasAnErrorField);
        return reportsErrors ? Optional.of(ERROR_IN_SUCCESS) : Optional.empty();
    }

    // springdoc writes */* for a body whose type the controller does not name; such a body is JSON in Spring.
    private static boolean isJson(ApiMediaType mediaType) {
        String name = mediaType.name().toLowerCase(Locale.ROOT);
        return name.contains("json") || name.equals(ANY_TYPE);
    }

    private static boolean hasAnErrorField(ApiSchemaNode schema) {
        return schema.shape().properties().defined().stream()
                .map(name -> name.toLowerCase(Locale.ROOT).replace("_", "").replace("-", ""))
                .anyMatch(ERROR_FIELDS::contains);
    }
}
