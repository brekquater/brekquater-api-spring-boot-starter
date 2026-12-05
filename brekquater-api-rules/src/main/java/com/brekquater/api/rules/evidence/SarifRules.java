// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.util.Optional;
import java.util.stream.Stream;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

/**
 * Finds the description of the rule a result is about. SARIF keeps descriptions with the tool's driver or with one of
 * its extensions, and a result points at one by position, by ID, or both.
 */
final class SarifRules {

    private final JsonNode tool;

    SarifRules(JsonNode tool) {
        this.tool = tool;
    }

    /** Returns the description of the rule {@code result} is about; a missing node when the tool gives none. */
    JsonNode describing(JsonNode result) {
        JsonNode component = componentOf(result.path("rule").path("toolComponent"));
        int position = result.path("rule").path("index").asInt(result.path("ruleIndex").asInt(-1));
        JsonNode atPosition = component.path("rules").path(position);
        return fits(atPosition, idIn(result)) ? atPosition : named(idIn(result));
    }

    /** Returns the ID {@code result} names its rule by; empty when it only points at a position. */
    static String idIn(JsonNode result) {
        return result.path("ruleId").stringValue(result.path("rule").path("id").stringValue(""));
    }

    // A result's ID can name a variant of the rule, such as "R/variant" for the rule "R".
    private static boolean fits(JsonNode rule, String id) {
        String described = rule.path("id").stringValue("");
        return !rule.isMissingNode() && (id.isEmpty() || id.equals(described) || id.startsWith(described + "/"));
    }

    // A reference without a component means the driver.
    private JsonNode componentOf(JsonNode reference) {
        int extension = reference.path("index").asInt(-1);
        return extension < 0 ? tool.path("driver") : tool.path("extensions").path(extension);
    }

    private JsonNode named(String id) {
        Stream<JsonNode> components =
                Stream.concat(Stream.of(tool.path("driver")), tool.path("extensions").values().stream());
        Optional<JsonNode> rule = components.flatMap(component -> component.path("rules").values().stream())
                .filter(candidate -> !id.isEmpty() && candidate.path("id").stringValue("").equals(id))
                .findFirst();
        return rule.orElseGet(MissingNode::getInstance);
    }
}
