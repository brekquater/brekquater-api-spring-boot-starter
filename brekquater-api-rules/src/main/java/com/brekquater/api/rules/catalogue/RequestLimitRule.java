// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;

/**
 * Base for rules that ask schemas a client can send to limit their size (Template Method pattern). A subclass says
 * which schemas need a limit and whether one has it. Responses are not checked: their size is the server's choice.
 */
abstract class RequestLimitRule extends OpenApiRule<ApiSchemaNode> {

    private final Explanation unlimited;

    RequestLimitRule(Explanation unlimited) {
        this.unlimited = unlimited;
    }

    abstract boolean needsLimit(ApiSchemaNode schema, OpenApiContext document);

    abstract boolean isLimited(ApiSchemaNode schema);

    @Override
    public final Severity severity() {
        return Severity.INFO;
    }

    @Override
    public final Category category() {
        return Category.SECURITY;
    }

    @Override
    protected final List<ApiSchemaNode> targets(OpenApiContext document) {
        return ReachableSchemas.inRequests(document).stream().filter(schema -> needsLimit(schema, document)).toList();
    }

    @Override
    protected final JsonPointer locate(ApiSchemaNode schema) {
        return schema.pointer();
    }

    @Override
    protected final Optional<Explanation> check(ApiSchemaNode schema, OpenApiContext document) {
        return isLimited(schema) ? Optional.empty() : Optional.of(unlimited);
    }
}
