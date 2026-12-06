// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiChanges;
import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleResult;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;

/**
 * BQ-EVO-010: {@code info.version} is not lower than the version of the baseline document. A version that goes
 * backwards leaves tools that compare releases, and the people who read them, without a reliable order.
 */
public final class VersionDidNotGoBackwards implements Rule {

    private static final String INFO_VERSION = "/info/version";

    @Override
    public String id() {
        return "BQ-EVO-010";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.DESIGN;
    }

    @Override
    public RuleInput input() {
        return RuleInput.BASELINE;
    }

    @Override
    public RuleResult evaluate(AssessmentContext context) {
        return context.changes().map(this::evaluate).orElse(RuleResult.notApplicable());
    }

    private RuleResult evaluate(ApiChanges changes) {
        Optional<ApiVersion> before = changes.baselineVersion().flatMap(ApiVersion::parse);
        Optional<ApiVersion> after = changes.currentVersion().flatMap(ApiVersion::parse);
        if (before.isEmpty() || after.isEmpty() || !before.get().comparableWith(after.get())) {
            return RuleResult.notApplicable();
        }
        boolean lower = after.get().compareTo(before.get()) < 0;
        return RuleResult.of(1, lower ? List.of(finding(changes)) : List.of());
    }

    private Finding finding(ApiChanges changes) {
        Explanation explanation = new Explanation(
                "The API version " + changes.currentVersion().orElseThrow().strip() + " is lower than "
                        + changes.baselineVersion().orElseThrow().strip() + ", the one of the baseline.",
                "Raise the version, or refresh the baseline if it came from the wrong release.");
        return Finding.of(this, new Evidence(RuleInput.BASELINE, INFO_VERSION), explanation);
    }
}
