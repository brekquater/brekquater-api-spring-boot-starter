// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.Severity;
import com.brekquater.api.rules.scoring.Grade;
import com.brekquater.api.rules.scoring.ScoringPolicy;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Applies the plugin's rule and score settings, the counterparts of {@code brekquater.api.rules.*} and
 * {@code brekquater.api.score.*}. Every mistake is an {@link IllegalArgumentException} that says what is wrong.
 */
final class Settings {

    private static final int MAXIMUM_SCORE = 100;

    private Settings() {}

    static RuleRegistry rules(RuleRegistry discovered, Set<String> disabled, Map<String, String> severities) {
        Map<String, Severity> overrides = severities.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> parse(Severity.class, entry.getValue())));
        return discovered.withSeverities(overrides).without(disabled);
    }

    /** Returns the default scoring with each given weight and grade minimum in place of the default one. */
    static ScoringPolicy scoring(Map<String, String> weights, Map<String, String> gradeMinimums) {
        ScoringPolicy defaults = ScoringPolicy.defaults();
        Map<Severity, BigDecimal> mergedWeights = new EnumMap<>(defaults.weights());
        weights.forEach((name, value) -> mergedWeights.put(parse(Severity.class, name), new BigDecimal(value.strip())));
        Map<Grade, Integer> mergedMinimums = new EnumMap<>(defaults.gradeMinimums());
        gradeMinimums.forEach(
                (name, value) -> mergedMinimums.put(parse(Grade.class, name), Integer.valueOf(value.strip())));
        requireDescending(mergedMinimums);
        return new ScoringPolicy(mergedWeights, mergedMinimums);
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new IllegalArgumentException(
                    "'" + name + "' is not one of " + List.of(type.getEnumConstants()) + ".", unknown);
        }
    }

    private static void requireDescending(Map<Grade, Integer> minimums) {
        int above = MAXIMUM_SCORE;
        for (Grade grade : List.of(Grade.A, Grade.B, Grade.C, Grade.D)) {
            int minimum = minimums.get(grade);
            if (minimum > above || minimum < 0) {
                throw new IllegalArgumentException("gradeMinimums must be between 0 and 100 with A >= B >= C >= D, "
                        + "for example the defaults 90, 75, 60, 40: " + minimums);
            }
            above = minimum;
        }
    }
}
