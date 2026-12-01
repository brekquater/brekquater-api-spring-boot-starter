// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.Severity;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class FailOnTest {

    private static List<Severity> failing(FailOn failOn) {
        return Arrays.stream(Severity.values())
                .filter(severity -> failOn.fails(finding(severity)))
                .toList();
    }

    private static Finding finding(Severity severity) {
        return new Finding("BQ-TST-901", severity, Category.SECURITY, "Unprotected.",
                new Evidence(RuleInput.OPENAPI, "/paths/~1orders/get"), "Protect it.", "https://x");
    }

    @Test
    void failsNothingWhenSetToNone() {
        assertThat(failing(FailOn.NONE)).isEmpty();
    }

    @Test
    void failsTheNamedSeverityAndEverythingMoreSerious() {
        assertThat(failing(FailOn.BLOCKER)).containsExactly(Severity.BLOCKER);
        assertThat(failing(FailOn.MAJOR)).containsExactly(Severity.BLOCKER, Severity.MAJOR);
        assertThat(failing(FailOn.MINOR)).containsExactly(Severity.BLOCKER, Severity.MAJOR, Severity.MINOR);
    }
}
