// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.util.List;
import java.util.Optional;

/**
 * How a test report shows that a test checks architecture. Only a broken rule is marked, by ArchUnit's message or
 * Spring Modulith's exception; a test that passed can only be known by the name of its suite.
 */
final class ArchitectureMarks {

    // Case matters: "SearchTest" must not count as an "ArchTest".
    private static final List<String> SUITE_SUFFIXES = List.of(
            "ArchitectureTest", "ArchitectureTests", "ArchTest", "ArchTests", "ArchUnitTest", "ArchUnitTests",
            "ModularityTest", "ModularityTests", "ArchitectureIT", "ModularityIT");
    private static final String ARCH_UNIT_MESSAGE = "Architecture Violation [Priority:";
    private static final String MODULITH_TYPE = "org.springframework.modulith.core.Violations";
    private static final String RULE_START = "Rule '";
    private static final String RULE_END = "' was violated (";
    private static final int LONGEST_DESCRIPTION = 200;

    private ArchitectureMarks() {}

    static boolean isArchitectureSuite(String suiteName) {
        return SUITE_SUFFIXES.stream().anyMatch(suiteName::endsWith);
    }

    static boolean isViolation(String failureType, String failureMessage) {
        return failureType.equals(MODULITH_TYPE) || failureMessage.startsWith(ARCH_UNIT_MESSAGE);
    }

    // The violation count and details after the description change with the code, so they are left out.
    static Optional<String> brokenRule(String failureMessage) {
        int start = failureMessage.indexOf(RULE_START);
        int end = failureMessage.indexOf(RULE_END);
        if (start < 0 || end < start + RULE_START.length()) {
            return Optional.empty();
        }
        String description = failureMessage.substring(start + RULE_START.length(), end);
        return Optional.of(description.substring(0, Math.min(description.length(), LONGEST_DESCRIPTION)));
    }
}
