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
import java.util.Optional;

/**
 * BQ-DES-026: an API that creates resources says somewhere that a client can repeat a request safely, with an
 * {@code Idempotency-Key} header. The header is still an IETF draft, so this is listed and not scored, and the
 * document as a whole is the one target.
 */
public final class ApiDocumentsIdempotencyKey extends OpenApiRule<List<ApiOperation>> {

    private static final String CREATED = "201";
    private static final String HEADER = "header";
    private static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    private static final Explanation NOT_REPEATABLE = new Explanation(
            "No POST that creates a resource accepts an Idempotency-Key header.",
            "Accept @RequestHeader(name = \"Idempotency-Key\", required = false) on the POST, and answer a repeated "
                    + "key with the first result.");

    @Override
    public String id() {
        return "BQ-DES-026";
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
    protected List<List<ApiOperation>> targets(OpenApiContext document) {
        List<ApiOperation> creations = document.operations().stream()
                .filter(operation -> operation.method() == HttpMethod.POST)
                .filter(operation -> operation.responses().stream().anyMatch(response -> CREATED.equals(response.code())))
                .toList();
        return creations.isEmpty() ? List.of() : List.of(creations);
    }

    @Override
    protected JsonPointer locate(List<ApiOperation> creations) {
        return JsonPointer.root().append("paths");
    }

    @Override
    protected Optional<Explanation> check(List<ApiOperation> creations, OpenApiContext document) {
        boolean accepted = creations.stream()
                .flatMap(operation -> operation.parameters().stream())
                .anyMatch(ApiDocumentsIdempotencyKey::isIdempotencyKey);
        return accepted ? Optional.empty() : Optional.of(NOT_REPEATABLE);
    }

    private static boolean isIdempotencyKey(ApiParameter parameter) {
        return HEADER.equals(parameter.location()) && IDEMPOTENCY_KEY.equalsIgnoreCase(parameter.name());
    }
}
