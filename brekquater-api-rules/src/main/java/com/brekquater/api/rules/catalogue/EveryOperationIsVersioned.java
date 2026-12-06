// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * BQ-DES-018: when some paths carry a version segment, the other operations of the API do too. INFO, because Spring
 * lets an application version only part of its paths, and the paths of Actuator and of a version or health check are
 * not part of the business API.
 */
public final class EveryOperationIsVersioned extends OpenApiRule<ApiOperation> {

    private static final Set<String> TECHNICAL_SEGMENTS = Set.of("actuator", "error");
    private static final Set<String> TECHNICAL_ENDPOINTS = Set.of("version", "health", "info");

    @Override
    public String id() {
        return "BQ-DES-018";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.DESIGN;
    }

    @Override
    protected List<ApiOperation> targets(OpenApiContext document) {
        List<ApiOperation> business = document.operations().stream()
                .filter(operation -> !isTechnical(operation.path()))
                .toList();
        boolean anyVersioned = business.stream().anyMatch(operation -> isVersioned(operation));
        return anyVersioned ? business : List.of();
    }

    @Override
    protected JsonPointer locate(ApiOperation target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation target, OpenApiContext document) {
        if (isVersioned(target)) {
            return Optional.empty();
        }
        long versioned = targets(document).stream().filter(EveryOperationIsVersioned::isVersioned).count();
        return Optional.of(new Explanation(
                target.method() + " " + target.path() + " has no version segment, while " + versioned + " other "
                        + (versioned == 1 ? "operation has one." : "operations have one."),
                "Move the handler under the same version prefix, for example @GetMapping(path = \"/api/{version}/...\", "
                        + "version = \"1\") with spring.mvc.apiversion.use.path-segment, or accept this when the "
                        + "endpoint is meant to stay unversioned."));
    }

    private static boolean isVersioned(ApiOperation operation) {
        return VersionSegment.in(operation.path()).isPresent();
    }

    private static boolean isTechnical(String path) {
        List<String> segments = List.of(path.replaceFirst("^/", "").split("/"));
        return segments.stream().anyMatch(TECHNICAL_SEGMENTS::contains)
                || TECHNICAL_ENDPOINTS.contains(segments.get(segments.size() - 1));
    }
}
