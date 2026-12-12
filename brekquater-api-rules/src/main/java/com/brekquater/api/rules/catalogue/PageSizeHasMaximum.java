// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiParameter;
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
import java.util.stream.Stream;

/**
 * BQ-SEC-021: the parameter by which a client chooses how much one page holds has a largest value. Without one a
 * client can ask for every row at once, and paging limits nothing.
 */
public final class PageSizeHasMaximum extends OpenApiRule<ApiOperation> {

    // Compared without case and without separators, so "page_size", "pageSize" and "page-size" all match.
    private static final Set<String> PAGE_SIZE_PARAMETERS = Set.of("size", "pagesize", "perpage", "limit");

    private static final Explanation UNBOUNDED = new Explanation(
            "The page size has no maximum.",
            "Annotate the parameter with @Max(...) and validate it, so that springdoc documents the maximum.");

    @Override
    public String id() {
        return "BQ-SEC-021";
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
                .filter(operation -> operation.method() == HttpMethod.GET)
                .filter(operation -> pageSizes(operation).findAny().isPresent())
                .toList();
    }

    @Override
    protected JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        boolean bounded = pageSizes(operation).allMatch(ApiParameter::boundedAbove);
        return bounded ? Optional.empty() : Optional.of(UNBOUNDED);
    }

    private static Stream<ApiParameter> pageSizes(ApiOperation operation) {
        return operation.parameters().stream()
                .filter(ApiParameter::inQuery)
                .filter(parameter -> PAGE_SIZE_PARAMETERS.contains(
                        parameter.name().replaceAll("[-_]", "").toLowerCase(Locale.ROOT)));
    }
}
