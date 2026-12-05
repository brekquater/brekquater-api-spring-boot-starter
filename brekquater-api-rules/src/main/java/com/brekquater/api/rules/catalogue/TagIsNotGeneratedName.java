// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * BQ-DOC-006: operations are grouped under names a reader understands. A tag that ends in {@code -controller} is the
 * one springdoc derives from the Java class when none is written.
 */
public final class TagIsNotGeneratedName extends OperationRule {

    private static final String GENERATED_SUFFIX = "-controller";

    @Override
    public String id() {
        return "BQ-DOC-006";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.DOCUMENTATION;
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation) {
        List<String> generated = operation.tags().stream()
                .filter(tag -> tag.toLowerCase(Locale.ROOT).endsWith(GENERATED_SUFFIX))
                .toList();
        return generated.isEmpty() ? Optional.empty() : Optional.of(generatedTags(generated));
    }

    private static Explanation generatedTags(List<String> tags) {
        return new Explanation(
                "Operation is grouped under the generated tag " + tags + ".",
                "Name the group on the controller, for example @Tag(name = \"Orders\").");
    }
}
