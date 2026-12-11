// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.Severity;

/** Test double: a rule with a bug that makes it throw. */
record ThrowingRule(String id) implements Rule {

    @Override
    public Severity severity() {
        return Severity.MAJOR;
    }

    @Override
    public Category category() {
        return Category.DESIGN;
    }

    @Override
    public RuleInput input() {
        return RuleInput.OPENAPI;
    }

    @Override
    public RuleResult evaluate(AssessmentContext context) {
        throw new IllegalStateException("a bug");
    }
}
