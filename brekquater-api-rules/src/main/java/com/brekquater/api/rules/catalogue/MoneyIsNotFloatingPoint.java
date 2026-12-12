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
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * BQ-DES-025: an amount of money is not a {@code float} or {@code double}, which cannot hold most decimal fractions
 * exactly. Money is recognised by the last word of the property's name, so the finding is listed and not scored.
 */
public final class MoneyIsNotFloatingPoint extends OpenApiRule<ApiSchemaNode> {

    private static final Set<String> MONEY = Set.of("amount", "price", "balance", "cost", "fee", "salary", "total");
    private static final Set<String> FLOATING_POINT = Set.of("float", "double");
    private static final String WORD_BOUNDARY = "(?<=[a-z0-9])(?=[A-Z])|[_-]";

    private static final Explanation INEXACT = new Explanation(
            "An amount of money is a floating point number.",
            "Use BigDecimal and declare @Schema(format = \"decimal\"), or count minor units in a long.");

    @Override
    public String id() {
        return "BQ-DES-025";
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
    protected List<ApiSchemaNode> targets(OpenApiContext document) {
        return document.schemas().stream().filter(MoneyIsNotFloatingPoint::isAmount).toList();
    }

    @Override
    protected JsonPointer locate(ApiSchemaNode schema) {
        return schema.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiSchemaNode schema, OpenApiContext document) {
        boolean floating = schema.shape().format().filter(FLOATING_POINT::contains).isPresent();
        return floating ? Optional.of(INEXACT) : Optional.empty();
    }

    private static boolean isAmount(ApiSchemaNode schema) {
        return schema.shape().types().contains("number")
                && schema.propertyName().map(MoneyIsNotFloatingPoint::lastWord).filter(MONEY::contains).isPresent();
    }

    private static String lastWord(String name) {
        String[] words = name.split(WORD_BOUNDARY);
        return words.length == 0 ? "" : words[words.length - 1].toLowerCase(Locale.ROOT);
    }
}
