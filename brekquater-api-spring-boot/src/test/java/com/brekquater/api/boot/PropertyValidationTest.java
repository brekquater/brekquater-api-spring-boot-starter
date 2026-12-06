// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brekquater.api.rules.RuleRegistry;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PropertyValidationTest {

    @Test
    void acceptsGradeMinimumsThatDescend() {
        assertThat(new BrekquaterApiProperties.Grades(90, 75, 60, 40)).isNotNull();
        assertThat(new BrekquaterApiProperties.Grades(50, 50, 50, 0)).isNotNull();
    }

    @Test
    void refusesGradeMinimumsThatDoNotDescendOrLeaveTheRange() {
        assertThatThrownBy(() -> new BrekquaterApiProperties.Grades(70, 75, 60, 40))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class)
                .hasMessageContaining("brekquater.api.score.grades");
        assertThatThrownBy(() -> new BrekquaterApiProperties.Grades(101, 75, 60, 40))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class);
        assertThatThrownBy(() -> new BrekquaterApiProperties.Grades(90, 75, 60, -1))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class);
    }

    @Test
    void acceptsCoverageTargetsFromZeroToOneHundred() {
        assertThat(new BrekquaterApiProperties.Thresholds(0, 100)).isNotNull();
    }

    @Test
    void refusesCoverageTargetsOutsideZeroToOneHundred() {
        assertThatThrownBy(() -> new BrekquaterApiProperties.Thresholds(-1, 70))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class)
                .hasMessageContaining("Use a whole percentage from 0 to 100.");
        assertThatThrownBy(() -> new BrekquaterApiProperties.Thresholds(80, 101))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class);
    }

    @Test
    void appliesRuleSettingsAndRemovesDisabledRules() {
        RuleRegistry discovered = RuleRegistry.fromServiceLoader();
        RuleRegistry selected = RuleSelection.of(discovered,
                new BrekquaterApiProperties.Rules(Set.of("BQ-DOC-001"), Map.of("BQ-SEC-001", com.brekquater.api.rules.Severity.BLOCKER)));

        assertThat(selected.ids()).doesNotContain("BQ-DOC-001").contains("BQ-SEC-001");
    }

    @Test
    void refusesADisabledRuleThatDoesNotExist() {
        assertThatThrownBy(() -> RuleSelection.of(RuleRegistry.fromServiceLoader(),
                new BrekquaterApiProperties.Rules(Set.of("BQ-TYPO-001"), Map.of())))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class)
                .hasMessageContaining("brekquater.api.rules.disabled");
    }

    @Test
    void refusesASeverityOverrideForARuleThatDoesNotExist() {
        assertThatThrownBy(() -> RuleSelection.of(RuleRegistry.fromServiceLoader(),
                new BrekquaterApiProperties.Rules(Set.of(), Map.of("BQ-TYPO-001", com.brekquater.api.rules.Severity.MINOR))))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class)
                .hasMessageContaining("brekquater.api.rules.severity-overrides");
    }

    @Test
    void refusesBlockerForANonSecurityRule() {
        assertThatThrownBy(() -> RuleSelection.of(RuleRegistry.fromServiceLoader(),
                new BrekquaterApiProperties.Rules(Set.of(), Map.of("BQ-DOC-001", com.brekquater.api.rules.Severity.BLOCKER))))
                .isInstanceOf(InvalidBrekquaterConfigurationException.class)
                .hasMessageContaining("BLOCKER is reserved for security rules");
    }
}
