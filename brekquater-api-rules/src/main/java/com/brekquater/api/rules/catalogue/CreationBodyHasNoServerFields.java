// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * BQ-SEC-023: the body that creates a resource does not let the client set what the server owns, such as its
 * identifier or the time it was created. A server that copies such a body onto its entity lets a client overwrite
 * them (mass assignment).
 *
 * <p>Only a {@code POST} that answers {@code 201} is taken to create something, and only the names below are taken
 * to be the server's: both keep the rule from guessing.
 */
public final class CreationBodyHasNoServerFields extends OpenApiRule<ApiOperation> {

    private static final String CREATED = "201";

    // Compared without case and without separators, so "created_at" and "createdAt" both match.
    private static final Set<String> SERVER_OWNED = Set.of("id", "createdat", "updatedat", "createdby", "updatedby");

    private static final String FIX = "Mark the field @Schema(accessMode = Schema.AccessMode.READ_ONLY), or accept a "
            + "request type that does not have it.";

    @Override
    public String id() {
        return "BQ-SEC-023";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.SECURITY;
    }

    @Override
    protected List<ApiOperation> targets(OpenApiContext document) {
        return document.operations().stream()
                .filter(operation -> operation.method() == HttpMethod.POST)
                .filter(operation -> operation.responses().stream().anyMatch(response -> CREATED.equals(response.code())))
                .filter(operation -> !operation.requestContent().isEmpty())
                .toList();
    }

    @Override
    protected JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        String writable = operation.requestContent().stream()
                .flatMap(CreationBodyHasNoServerFields::serverFields)
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));
        return writable.isEmpty()
                ? Optional.empty()
                : Optional.of(new Explanation(
                        "The body that creates the resource lets the client set: " + writable + ".", FIX));
    }

    private static Stream<String> serverFields(ApiMediaType mediaType) {
        return mediaType.bodyProperties().stream()
                .filter(name -> !mediaType.readOnlyProperties().contains(name))
                .filter(name -> SERVER_OWNED.contains(name.replace("_", "").toLowerCase(Locale.ROOT)));
    }
}
