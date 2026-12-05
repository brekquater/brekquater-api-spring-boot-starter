// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.Set;

/**
 * BQ-ERR-003: an operation that needs authentication documents {@code 401}, so clients know what a missing or
 * expired credential looks like. A {@code 4XX} range or {@code default} response counts.
 */
public final class SecuredOperationDocuments401 extends DocumentedStatusRule {

    private static final Explanation MISSING = new Explanation(
            "Secured operation documents no 401 response.",
            "Add the 401 response to the secured operations with an OpenApiCustomizer bean. An @ApiResponse annotation "
                    + "on a method without @ResponseStatus replaces the 200 springdoc documents.");

    /** Creates the rule. */
    public SecuredOperationDocuments401() {
        super(Set.of("401", "4XX", "default"), MISSING);
    }

    @Override
    public String id() {
        return "BQ-ERR-003";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.ERRORS;
    }

    @Override
    boolean appliesTo(ApiOperation operation, OpenApiContext document) {
        return !operation.markedPublic() && Authentication.isRequired(operation, document);
    }
}
