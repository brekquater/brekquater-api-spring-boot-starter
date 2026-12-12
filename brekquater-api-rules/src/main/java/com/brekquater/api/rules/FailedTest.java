// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.Objects;
import java.util.Optional;

/**
 * A test that failed or ended with an error.
 *
 * @param className the test class, as the test report names it
 * @param name the test method or display name
 * @param architectureViolation whether it failed because an ArchUnit or Spring Modulith rule is broken
 * @param brokenRule the description of that rule, when the report has it
 * @param quotesFindings whether the failure names a rule of this catalogue, as a test of the API's own assessment does
 */
public record FailedTest(
        String className,
        String name,
        boolean architectureViolation,
        Optional<String> brokenRule,
        boolean quotesFindings) {

    public FailedTest {
        Objects.requireNonNull(className, "className");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(brokenRule, "brokenRule");
        if (brokenRule.isPresent() && !architectureViolation) {
            throw new IllegalArgumentException("Only an architecture violation breaks a rule: " + className);
        }
    }

    /** Returns a failed test that names no rule of this catalogue. */
    public FailedTest(String className, String name, boolean architectureViolation, Optional<String> brokenRule) {
        this(className, name, architectureViolation, brokenRule, false);
    }

    /** Returns a failed test that is not an architecture violation. */
    public FailedTest(String className, String name) {
        this(className, name, false, Optional.empty());
    }

    /** Returns the test as {@code Class#method}, the form developers search for. */
    public String location() {
        return className + "#" + name;
    }
}
