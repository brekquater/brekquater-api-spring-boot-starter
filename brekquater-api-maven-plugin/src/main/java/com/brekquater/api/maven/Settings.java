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
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reads the plugin's rule and score settings, the counterparts of {@code brekquater.api.rules.*} and
 * {@code brekquater.api.score.*}. Every mistake is an {@link IllegalArgumentException} that names the parameter.
 */
final class Settings {

    private static final int MAXIMUM_SCORE = 100;

    private Settings() {}

    static FailOn failOn(String value) {
        return constant(FailOn.class, "failOn", value);
    }

    static RuleRegistry rules(RuleRegistry discovered, Set<String> disabled, Map<String, String> severities) {
        // Maven turns an empty <disabledRule/> into a null.
        if (disabled.stream().anyMatch(ruleId -> ruleId == null || ruleId.isBlank())) {
            throw new IllegalArgumentException("disabledRules has an empty entry.");
        }
        Map<String, Severity> overrides = severities.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> constant(Severity.class, "severityOverrides." + entry.getKey(), entry.getValue())));
        return discovered.withSeverities(overrides).without(disabled);
    }

    /** Returns the default scoring with each given weight and grade minimum in place of the default one. */
    static ScoringPolicy scoring(Map<String, String> weights, Map<String, String> gradeMinimums) {
        ScoringPolicy defaults = ScoringPolicy.defaults();
        Map<Severity, BigDecimal> mergedWeights = new EnumMap<>(defaults.weights());
        weights.forEach((name, value) -> mergedWeights.put(
                constant(Severity.class, "scoreWeights", name),
                number("scoreWeights." + name, value, BigDecimal::new)));
        Map<Grade, Integer> mergedMinimums = new EnumMap<>(defaults.gradeMinimums());
        gradeMinimums.forEach((name, value) -> mergedMinimums.put(
                constant(Grade.class, "gradeMinimums", name),
                number("gradeMinimums." + name, value, Integer::valueOf)));
        requireDescending(mergedMinimums);
        return new ScoringPolicy(mergedWeights, mergedMinimums);
    }

    private static <E extends Enum<E>> E constant(Class<E> type, String parameter, String value) {
        String name = required(parameter, value).toUpperCase(Locale.ROOT);
        return List.of(type.getEnumConstants()).stream()
                .filter(constant -> constant.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(parameter + ": '" + value + "' is not one of "
                        + List.of(type.getEnumConstants()) + "."));
    }

    private static <T> T number(String parameter, String value, Function<String, T> parser) {
        String text = required(parameter, value);
        try {
            return parser.apply(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(parameter + ": '" + value + "' is not a number.", exception);
        }
    }

    // Maven turns an empty element into a null.
    private static String required(String parameter, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(parameter + " is empty.");
        }
        return value.strip();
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
