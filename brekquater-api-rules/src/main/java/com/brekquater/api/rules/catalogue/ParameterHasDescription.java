// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiParameter;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;

/**
 * BQ-DOC-005: every parameter says what it means. A name and a type do not tell a client the unit, the default or
 * what leaving it out does. One finding per operation names the parameters without a description.
 */
public final class ParameterHasDescription extends SelectedOperationRule {

    /** Creates the rule. */
    public ParameterHasDescription() {
        super("BQ-DOC-005", Severity.MINOR, Category.DOCUMENTATION);
    }

    @Override
    boolean appliesTo(ApiOperation operation) {
        return !operation.parameters().isEmpty();
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation, OpenApiContext document) {
        List<String> silent = operation.parameters().stream()
                .filter(parameter -> parameter.description().filter(text -> !text.isBlank()).isEmpty())
                .map(ApiParameter::name)
                .toList();
        return silent.isEmpty() ? Optional.empty() : Optional.of(undescribed(silent));
    }

    private static Explanation undescribed(List<String> names) {
        return new Explanation(
                "Parameters " + names + " have no description.",
                "Describe each one with @Parameter(description = \"...\") on the method argument.");
    }
}
