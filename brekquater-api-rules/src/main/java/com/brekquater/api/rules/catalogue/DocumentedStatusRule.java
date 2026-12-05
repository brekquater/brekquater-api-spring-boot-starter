// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Base for rules that ask some operations to document one of a set of statuses (Template Method pattern). A subclass
 * says which operations it applies to; the walk and the matching of status codes are here.
 */
abstract class DocumentedStatusRule extends OpenApiRule<ApiOperation> {

    private final Set<String> accepted;
    private final Explanation missing;

    DocumentedStatusRule(Set<String> accepted, Explanation missing) {
        this.accepted = Set.copyOf(accepted);
        this.missing = missing;
    }

    /** Returns whether the operation has to document one of the statuses. */
    abstract boolean appliesTo(ApiOperation operation, OpenApiContext document);

    @Override
    protected final List<ApiOperation> targets(OpenApiContext document) {
        return document.operations().stream().filter(operation -> appliesTo(operation, document)).toList();
    }

    @Override
    protected final JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }

    @Override
    protected final Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        boolean documented = operation.responses().stream().map(ApiResponse::code).anyMatch(this::accepts);
        return documented ? Optional.empty() : Optional.of(missing);
    }

    private boolean accepts(String code) {
        return accepted.stream().anyMatch(code::equalsIgnoreCase);
    }
}
