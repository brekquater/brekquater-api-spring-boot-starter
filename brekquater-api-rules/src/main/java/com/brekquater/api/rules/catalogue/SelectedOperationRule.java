// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.List;

/**
 * Base for rules that judge some operations, each on its own (Template Method pattern). A subclass says which ones it
 * applies to; {@code OperationRule} is for rules that judge every operation.
 */
abstract class SelectedOperationRule extends DeclaredRule<ApiOperation> {

    private static final String CREATED = "201";

    SelectedOperationRule(String id, Severity severity, Category category) {
        super(id, severity, category);
    }

    /** Returns whether the operation is one the rule judges. */
    abstract boolean appliesTo(ApiOperation operation);

    /** Tells whether the operation creates a resource: a {@code POST} that documents {@code 201}. */
    static boolean createsResource(ApiOperation operation) {
        return operation.method() == HttpMethod.POST
                && operation.responses().stream().anyMatch(response -> CREATED.equals(response.code()));
    }

    @Override
    protected final List<ApiOperation> targets(OpenApiContext document) {
        return document.operations().stream().filter(this::appliesTo).toList();
    }

    @Override
    protected final JsonPointer locate(ApiOperation operation) {
        return operation.pointer();
    }
}
