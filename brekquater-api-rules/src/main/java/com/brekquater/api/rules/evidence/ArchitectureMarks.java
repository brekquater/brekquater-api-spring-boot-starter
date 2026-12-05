// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * How a test report shows that a test checks architecture. Only a broken rule is marked, by ArchUnit's message or
 * Spring Modulith's exception; a test that passed can only be known by the name of its suite.
 */
final class ArchitectureMarks {

    // Case matters: "SearchTest" must not count as an "ArchTest".
    private static final List<String> SUITE_SUFFIXES = List.of(
            "ArchitectureTest", "ArchitectureTests", "ArchTest", "ArchTests", "ArchUnitTest", "ArchUnitTests",
            "ModularityTest", "ModularityTests", "ArchitectureIT", "ModularityIT");
    // Surefire writes the assertion's message; Gradle puts the exception class in front of it.
    private static final Pattern ARCH_UNIT_MESSAGE =
            Pattern.compile("^(java\\.lang\\.AssertionError: )?Architecture Violation \\[Priority:");
    private static final Pattern NESTED_CLASS = Pattern.compile("\\$");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final String MODULITH_TYPE = "org.springframework.modulith.core.Violations";
    private static final String RULE_START = "Rule '";
    private static final String RULE_END = "' was violated (";
    private static final int LONGEST_DESCRIPTION = 500;
    private static final String CUT = "...";

    private ArchitectureMarks() {}

    // Tests of a @Nested class are reported as "Outer$Inner"; either name can say what they check.
    static boolean isArchitectureSuite(String suiteName) {
        return Arrays.stream(NESTED_CLASS.split(suiteName))
                .anyMatch(className -> SUITE_SUFFIXES.stream().anyMatch(className::endsWith));
    }

    static boolean isViolation(String failureType, String failureMessage) {
        return failureType.equals(MODULITH_TYPE) || ARCH_UNIT_MESSAGE.matcher(failureMessage).find();
    }

    // The violation count and details after the description change with the code, so they are left out.
    static Optional<String> brokenRule(String failureMessage) {
        int start = failureMessage.indexOf(RULE_START);
        int end = failureMessage.indexOf(RULE_END);
        if (start < 0 || end < start + RULE_START.length()) {
            return Optional.empty();
        }
        return Optional.of(onOneLine(failureMessage.substring(start + RULE_START.length(), end)));
    }

    // ArchUnit describes some rules, such as a layered architecture, over several lines.
    private static String onOneLine(String description) {
        String line = WHITESPACE.matcher(description).replaceAll(" ").strip();
        return line.length() <= LONGEST_DESCRIPTION ? line : line.substring(0, LONGEST_DESCRIPTION) + CUT;
    }
}
