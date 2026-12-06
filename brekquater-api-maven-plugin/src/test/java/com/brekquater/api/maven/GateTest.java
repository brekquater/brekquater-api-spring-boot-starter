// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.Severity;
import java.util.List;
import org.apache.maven.plugin.MojoFailureException;
import org.junit.jupiter.api.Test;

class GateTest {

    private static Finding finding(Severity severity) {
        return new Finding("BQ-TST-901", severity, Category.DESIGN, "Wrong.",
                new Evidence(RuleInput.OPENAPI, "/paths"), "Fix it.", "https://x");
    }

    @Test
    void failsAFindingOfTheThresholdSeverityOrWorse() {
        Gate gate = new Gate(FailOn.MAJOR, finding -> false);

        assertThat(gate.fails(finding(Severity.BLOCKER))).isTrue();
        assertThat(gate.fails(finding(Severity.MAJOR))).isTrue();
        assertThat(gate.fails(finding(Severity.MINOR))).isFalse();
    }

    @Test
    void doesNotFailAnAcceptedFindingWhateverItsSeverity() {
        Gate gate = new Gate(FailOn.MINOR, finding -> true);

        assertThat(gate.fails(finding(Severity.BLOCKER))).isFalse();
    }

    @Test
    void passesWhateverIsFoundWhenFailOnIsNone() {
        Gate gate = new Gate(FailOn.NONE, finding -> false);

        assertThatCode(() -> gate.enforce(List.of(finding(Severity.BLOCKER)), List.of("A gap.")))
                .doesNotThrowAnyException();
    }

    @Test
    void failsWhenFindingsOfTheThresholdRemain() {
        Gate gate = new Gate(FailOn.MAJOR, finding -> false);

        assertThatThrownBy(() -> gate.enforce(List.of(finding(Severity.MAJOR), finding(Severity.MINOR)), List.of()))
                .isInstanceOf(MojoFailureException.class)
                .hasMessageContaining("Findings of severity MAJOR or worse: 1");
    }

    @Test
    void failsAnIncompleteCheckEvenWithoutFindings() {
        Gate gate = new Gate(FailOn.MAJOR, finding -> false);

        assertThatThrownBy(() -> gate.enforce(List.of(), List.of("The report is missing.")))
                .isInstanceOf(MojoFailureException.class)
                .hasMessageContaining("The check is incomplete")
                .hasMessageContaining("The report is missing.");
    }

    @Test
    void passesWhenNothingSeriousIsLeft() {
        Gate gate = new Gate(FailOn.MAJOR, finding -> false);

        assertThatCode(() -> gate.enforce(List.of(finding(Severity.MINOR)), List.of())).doesNotThrowAnyException();
    }
}
