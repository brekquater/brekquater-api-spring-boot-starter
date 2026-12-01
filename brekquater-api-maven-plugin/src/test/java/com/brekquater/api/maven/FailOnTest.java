// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.Severity;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class FailOnTest {

    private static List<Severity> failing(FailOn failOn) {
        return Arrays.stream(Severity.values()).filter(failOn::fails).toList();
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
