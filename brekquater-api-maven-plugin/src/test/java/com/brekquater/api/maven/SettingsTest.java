// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.scoring.Grade;
import com.brekquater.api.rules.scoring.ScoringPolicy;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SettingsTest {

    private final RuleRegistry discovered = RuleRegistry.fromServiceLoader();

    @Test
    void disablesRulesAndOverridesSeverities() {
        RuleRegistry rules = Settings.rules(discovered, Set.of("BQ-DOC-001"), Map.of("BQ-ERR-001", "minor"));

        assertThat(rules.ids()).doesNotContain("BQ-DOC-001");
        assertThat(rules.rules()).filteredOn(rule -> rule.id().equals("BQ-ERR-001"))
                .extracting(Rule::severity)
                .containsExactly(Severity.MINOR);
    }

    @Test
    void rejectsAnUnknownRuleOrSeverity() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.rules(discovered, Set.of("BQ-TYPO-001"), Map.of()))
                .withMessageContaining("BQ-TYPO-001");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.rules(discovered, Set.of(), Map.of("BQ-ERR-001", "SEVERE")))
                .withMessageContaining("'SEVERE' is not one of");
    }

    @Test
    void keepsEveryDefaultTheScoreSettingsDoNotName() {
        ScoringPolicy policy = Settings.scoring(Map.of("INFO", "1"), Map.of("A", "95"));

        assertThat(policy.weightOf(Severity.INFO)).isEqualByComparingTo("1");
        assertThat(policy.weightOf(Severity.MAJOR)).isEqualByComparingTo("7.5");
        assertThat(policy.gradeMinimums()).containsEntry(Grade.A, 95).containsEntry(Grade.B, 75);
    }

    @Test
    void rejectsGradeMinimumsThatAreOutOfOrderOrOutOfRange() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.scoring(Map.of(), Map.of("B", "95")))
                .withMessageContaining("A >= B >= C >= D");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.scoring(Map.of(), Map.of("A", "101")))
                .withMessageContaining("between 0 and 100");
    }

    @Test
    void namesTheParameterAndValueOfANumberThatIsNotOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.scoring(Map.of("MAJOR", "high"), Map.of()))
                .withMessage("scoreWeights.MAJOR: 'high' is not a number.");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.scoring(Map.of(), Map.of("A", "top")))
                .withMessage("gradeMinimums.A: 'top' is not a number.");
    }

    @Test
    void namesTheParameterOfAnEmptyEntry() {
        // Maven passes an empty element on as a null.
        Map<String, String> empty = Collections.singletonMap("BQ-ERR-001", null);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.rules(discovered, Set.of(), empty))
                .withMessage("severityOverrides.BQ-ERR-001 is empty.");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.rules(discovered, Collections.singleton(null), Map.of()))
                .withMessage("disabledRules has an empty entry.");
    }

    @Test
    void readsFailOnInAnyCase() {
        assertThat(Settings.failOn("major")).isEqualTo(FailOn.MAJOR);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.failOn("SEVERE"))
                .withMessageStartingWith("failOn: 'SEVERE' is not one of");
    }

    @Test
    void treatsABlankEntryAsEmpty() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.rules(discovered, Set.of(" "), Map.of()))
                .withMessage("disabledRules has an empty entry.");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.rules(discovered, Set.of(), Map.of("BQ-ERR-001", " ")))
                .withMessage("severityOverrides.BQ-ERR-001 is empty.");
    }

    @Test
    void rejectsAGradeMinimumBelowZero() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Settings.scoring(Map.of(), Map.of("D", "-1")))
                .withMessageContaining("between 0 and 100");
    }
}
