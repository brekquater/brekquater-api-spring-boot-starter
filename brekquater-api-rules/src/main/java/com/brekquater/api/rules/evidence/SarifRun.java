// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.SourcePlace;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/** One run of one tool in a SARIF log. */
final class SarifRun {

    private static final String UNNAMED = "unnamed";

    private final JsonNode run;
    private final SourcePaths paths;
    private final SarifRules rules;

    SarifRun(JsonNode run, SourcePaths paths) {
        this.run = run;
        this.paths = paths;
        this.rules = new SarifRules(run.path("tool"));
    }

    /** Whether the run holds a scan; a run without results only describes a tool and its rules. */
    boolean scanned() {
        return run.path("results").isArray();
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

    // None of what is left out is a problem the code still has and nobody has dealt with.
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
        JsonNode rule = rules.describing(result);
        return level(result, rule).map(level -> new AnalysisIssue(
                level,
                toolName(),
                ruleId(result, rule),
                SarifMessage.of(result, rule),
                place(result),
                helpUrl(rule),
                SarifSecurity.isTagged(rule),
                SarifSecurity.score(rule)));
    }

    private String toolName() {
        return run.path("tool").path("driver").path("name").stringValue(UNNAMED);
    }

    private static String ruleId(JsonNode result, JsonNode rule) {
        String named = SarifRules.idIn(result);
        return named.isEmpty() ? rule.path("id").stringValue(UNNAMED) : named;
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

    private SourcePlace place(JsonNode result) {
        JsonNode location = result.path("locations").path(0).path("physicalLocation");
        String path = paths.relative(artifactOf(location), run.path("originalUriBaseIds"));
        return new SourcePlace(path, Math.max(0, location.path("region").path("startLine").asInt(0)));
    }

    // A result may give its file only as a position in the run's list of artifacts.
    private JsonNode artifactOf(JsonNode physicalLocation) {
        JsonNode named = physicalLocation.path("artifactLocation");
        int position = named.path("index").asInt(-1);
        return named.has("uri") || position < 0 ? named : run.path("artifacts").path(position).path("location");
    }

    private static Optional<String> helpUrl(JsonNode rule) {
        return Optional.of(rule.path("helpUri").stringValue(""))
                .filter(url -> url.startsWith("https://") || url.startsWith("http://"));
    }
}
