// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;

/** Base for rules that state their ID, severity and category once, to the constructor. */
abstract class DeclaredRule<T> extends OpenApiRule<T> {

    private final String id;
    private final Severity severity;
    private final Category category;

    DeclaredRule(String id, Severity severity, Category category) {
        this.id = id;
        this.severity = severity;
        this.category = category;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final Severity severity() {
        return severity;
    }

    @Override
    public final Category category() {
        return category;
    }
}
