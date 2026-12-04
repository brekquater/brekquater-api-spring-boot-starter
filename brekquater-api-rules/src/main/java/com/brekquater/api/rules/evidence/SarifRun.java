// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.SourcePlace;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;

/** One run of one tool in a SARIF log. */
final class SarifRun {

    private static final int MAXIMUM_MESSAGE_LENGTH = 500;
    private static final String UNNAMED = "unnamed";

    private final JsonNode run;
    private final SourcePaths paths;
    private final Map<String, JsonNode> rules;

    SarifRun(JsonNode run, SourcePaths paths) {
        this.run = run;
        this.paths = paths;
        this.rules = run.path("tool").path("driver").path("rules").values().stream()
                .collect(Collectors.toMap(rule -> rule.path("id").stringValue(""), rule -> rule, (first, next) -> first));
    }

    boolean failed() {
        return run.path("invocations").values().stream()
                .anyMatch(invocation -> !invocation.path("executionSuccessful").asBoolean(true));
    }

    List<AnalysisIssue> issues() {
        return run.path("results").values().stream()
                .filter(SarifRun::counts)
                .flatMap(result -> issue(result).stream())
                .toList();
    }

    // Left out: results that are not failures, that someone suppressed, and that a baseline says are gone.
    private static boolean counts(JsonNode result) {
        return result.path("kind").stringValue("fail").equals("fail")
                && !result.path("baselineState").stringValue("").equals("absent")
                && !isSuppressed(result);
    }

    // SARIF: a suppression that is still under review, or was rejected, does not suppress the result.
    private static boolean isSuppressed(JsonNode result) {
        JsonNode suppressions = result.path("suppressions");
        return !suppressions.values().isEmpty()
                && suppressions.values().stream()
                        .allMatch(one -> one.path("status").stringValue("accepted").equals("accepted"));
    }

    private Optional<AnalysisIssue> issue(JsonNode result) {
        String ruleId = ruleId(result);
        JsonNode rule = rules.getOrDefault(ruleId, result.path("rule"));
        return level(result, rule).map(level -> new AnalysisIssue(
                level, toolName(), ruleId, message(result, rule), place(result), helpUrl(rule)));
    }

    private String toolName() {
        return run.path("tool").path("driver").path("name").stringValue(UNNAMED);
    }

    private String ruleId(JsonNode result) {
        String named = result.path("ruleId").stringValue(result.path("rule").path("id").stringValue(""));
        if (!named.isEmpty()) {
            return named;
        }
        int index = result.path("ruleIndex").asInt(-1);
        return run.path("tool").path("driver").path("rules").path(index).path("id").stringValue(UNNAMED);
    }

    // SARIF's order: the result's own level, else the rule's default, else warning. The level "none" is no problem.
    private static Optional<AnalysisLevel> level(JsonNode result, JsonNode rule) {
        String ruleDefault = rule.path("defaultConfiguration").path("level").stringValue("warning");
        return switch (result.path("level").stringValue(ruleDefault).toLowerCase(Locale.ROOT)) {
            case "none" -> Optional.empty();
            case "error" -> Optional.of(AnalysisLevel.ERROR);
            case "note" -> Optional.of(AnalysisLevel.NOTE);
            default -> Optional.of(AnalysisLevel.WARNING);
        };
    }

    private static String message(JsonNode result, JsonNode rule) {
        String described = rule.path("shortDescription").path("text").stringValue("The tool gave no message.");
        String text = result.path("message").path("text").stringValue(described).strip().replaceAll("\\s+", " ");
        return text.length() <= MAXIMUM_MESSAGE_LENGTH ? text : text.substring(0, MAXIMUM_MESSAGE_LENGTH) + "…";
    }

    private SourcePlace place(JsonNode result) {
        JsonNode location = result.path("locations").path(0).path("physicalLocation");
        String path = paths.relative(location.path("artifactLocation"), run.path("originalUriBaseIds"));
        return new SourcePlace(path, Math.max(0, location.path("region").path("startLine").asInt(0)));
    }

    private static Optional<String> helpUrl(JsonNode rule) {
        return Optional.of(rule.path("helpUri").stringValue(""))
                .filter(url -> url.startsWith("https://") || url.startsWith("http://"));
    }
}
