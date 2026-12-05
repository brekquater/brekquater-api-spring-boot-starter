// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.util.Optional;
import tools.jackson.databind.JsonNode;

/**
 * What a SARIF rule says about security, in the two ways tools write it: a {@code security} tag, as SpotBugs with
 * Find Security Bugs, PMD, Semgrep and Trivy do, or GitHub's {@code security-severity} score.
 */
final class SarifSecurity {

    private static final String TAG = "security";
    private static final String SCORE = "security-severity";
    private static final double HIGHEST_SCORE = 10;

    private SarifSecurity() {}

    static boolean isTagged(JsonNode rule) {
        return rule.path("properties").path("tags").values().stream()
                .anyMatch(tag -> tag.stringValue("").equalsIgnoreCase(TAG));
    }

    // GitHub treats a value outside the range, such as the 0.0 of a problem of unknown severity, as no score.
    static Optional<Double> score(JsonNode rule) {
        JsonNode written = rule.path("properties").path(SCORE);
        String text = written.isNumber() ? written.numberValue().toString() : written.stringValue("");
        return number(text).filter(score -> score > 0 && score <= HIGHEST_SCORE);
    }

    private static Optional<Double> number(String text) {
        try {
            return Optional.of(Double.parseDouble(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
