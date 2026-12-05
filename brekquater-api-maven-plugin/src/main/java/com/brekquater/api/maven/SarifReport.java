// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.Severity;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Writes findings as SARIF 2.1.0, with the members GitHub code scanning requires (Builder pattern over a JSON tree).
 * An accepted finding is written too, marked as suppressed, so that it does not look fixed. Problems in the code are
 * left out: the tool's own SARIF file reports them, on their lines, and repeating them would double every alert.
 */
final class SarifReport {

    private static final String SCHEMA = "https://json.schemastore.org/sarif-2.1.0.json";
    private static final String HOME = "https://starter.brekquater.com/api/";
    private static final JsonMapper JSON = JsonMapper.shared();

    private final SarifPlaces places;
    private final Function<Finding, String> fingerprints;
    private final Predicate<Finding> accepted;

    /**
     * Writes findings at {@code places}.
     *
     * @param fingerprints gives each finding a text that stays the same from one build to the next
     * @param accepted tells which findings the project has accepted
     */
    SarifReport(SarifPlaces places, Function<Finding, String> fingerprints, Predicate<Finding> accepted) {
        this.places = places;
        this.fingerprints = fingerprints;
        this.accepted = accepted;
    }

    void write(List<Finding> all, String ruleSetVersion, Path file) throws IOException {
        List<Finding> findings = all.stream()
                .filter(finding -> finding.evidence().source() != RuleInput.STATIC_ANALYSIS)
                .toList();
        ObjectNode log = JSON.createObjectNode().put("$schema", SCHEMA).put("version", "2.1.0");
        ObjectNode run = log.putArray("runs").addObject();
        Map<String, Finding> rules = firstOfEachRule(findings);
        writeDriver(run.putObject("tool").putObject("driver").put("version", ruleSetVersion), rules);
        List<String> ruleIds = List.copyOf(rules.keySet());
        ArrayNode results = run.putArray("results");
        findings.forEach(finding -> writeResult(results.addObject(), finding, ruleIds.indexOf(finding.ruleId())));
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(log),
                StandardCharsets.UTF_8);
    }

    private static Map<String, Finding> firstOfEachRule(List<Finding> findings) {
        return findings.stream()
                .collect(Collectors.toMap(Finding::ruleId, finding -> finding, (first, next) -> first,
                        LinkedHashMap::new));
    }

    private static void writeDriver(ObjectNode driver, Map<String, Finding> rules) {
        driver.put("name", "Brekquater API").put("informationUri", HOME);
        ArrayNode descriptors = driver.putArray("rules");
        rules.values().forEach(finding -> writeRule(descriptors.addObject(), finding));
    }

    private static void writeRule(ObjectNode rule, Finding finding) {
        RulePage page = RulePage.of(finding.ruleId()).orElseGet(() -> withoutPage(finding));
        rule.put("id", finding.ruleId()).put("helpUri", finding.docUrl());
        rule.putObject("shortDescription").put("text", page.title());
        rule.putObject("fullDescription").put("text", page.description());
        rule.putObject("help").put("text", page.description() + " See " + finding.docUrl());
        rule.putObject("defaultConfiguration").put("level", level(finding.severity()));
        ObjectNode properties = rule.putObject("properties");
        properties.putArray("tags").add(finding.category().name().toLowerCase(Locale.ROOT));
        // GitHub reads this score only on rules tagged "security".
        if (finding.category() == Category.SECURITY) {
            properties.put("security-severity", securitySeverity(finding.severity()));
        }
    }

    private static RulePage withoutPage(Finding finding) {
        String title = finding.ruleId() + ": " + finding.category().name().toLowerCase(Locale.ROOT) + " rule";
        return new RulePage(title, title + ".");
    }

    private void writeResult(ObjectNode result, Finding finding, int ruleIndex) {
        result.put("ruleId", finding.ruleId()).put("ruleIndex", ruleIndex).put("level", level(finding.severity()));
        result.putObject("message").put("text", finding.message() + " " + finding.remediation());
        writeLocation(result.putArray("locations").addObject(), finding);
        result.putObject("partialFingerprints").put("primaryLocationLineHash", fingerprints.apply(finding));
        if (accepted.test(finding)) {
            result.putArray("suppressions")
                    .addObject()
                    .put("kind", "external")
                    .put("justification", "Accepted in brekquater-accepted.json.");
        }
    }

    private void writeLocation(ObjectNode location, Finding finding) {
        SarifPlaces.Place place = places.of(finding);
        ObjectNode physical = location.putObject("physicalLocation");
        physical.putObject("artifactLocation").put("uri", place.uri());
        physical.putObject("region").put("startLine", place.line());
        location.putArray("logicalLocations").addObject().put("fullyQualifiedName", finding.evidence().location());
    }

    private static String level(Severity severity) {
        return switch (severity) {
            case BLOCKER, MAJOR -> "error";
            case MINOR -> "warning";
            case INFO -> "note";
        };
    }

    // GitHub ranks security alerts by a score from 0 to 10: over 9 is critical, 7 high, 4 medium, below that low.
    private static String securitySeverity(Severity severity) {
        return switch (severity) {
            case BLOCKER -> "9.5";
            case MAJOR -> "8.0";
            case MINOR -> "5.0";
            case INFO -> "2.0";
        };
    }
}
