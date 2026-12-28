// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.Optional;

/**
 * BQ-DOC-012: a deprecated operation has a description, where clients learn what replaces it and until when it
 * works. {@code deprecated: true} alone says only that something will change.
 */
public final class DeprecatedOperationIsExplained extends SelectedOperationRule {

    private static final Explanation UNEXPLAINED = new Explanation(
            "Deprecated operation does not say what replaces it.",
            "Describe the replacement and the end date, for example @Operation(deprecated = true, description = "
                    + "\"Replaced by GET /v2/orders. Works until 2027-06-30.\").");

    /** Creates the rule. */
    public DeprecatedOperationIsExplained() {
        super("BQ-DOC-012", Severity.MINOR, Category.DOCUMENTATION);
    }

    @Override
    boolean appliesTo(ApiOperation operation) {
        return operation.deprecated();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation target, OpenApiContext document) {
        return target.description().filter(text -> !text.isBlank()).isPresent() ? Optional.empty() : Optional.of(UNEXPLAINED);
    }
}
