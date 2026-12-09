// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.SkippedRule;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConsoleSummaryTest {

    @Test
    void saysNothingAboutRulesThatAllRan() {
        assertThat(ConsoleSummary.notRun(List.of())).isEmpty();
    }

    @Test
    void namesEachMissingInputOnceInOrder() {
        List<SkippedRule> skipped = List.of(
                new SkippedRule("BQ-VUL-001", Category.SECURITY, RuleInput.VULNERABILITIES),
                new SkippedRule("BQ-VUL-002", Category.SECURITY, RuleInput.VULNERABILITIES),
                new SkippedRule("BQ-TST-001", Category.TESTING, RuleInput.COVERAGE));

        assertThat(ConsoleSummary.notRun(skipped)).contains(
                "Rules that did not run for lack of an input: 3 (COVERAGE, VULNERABILITIES).");
    }

    @Test
    void saysNothingAboutAcceptedFindingsWhenThereAreNone() {
        assertThat(ConsoleSummary.accepted(AcceptedFindings.of(List.of()), List.of(), List.of())).isEmpty();
    }
}
