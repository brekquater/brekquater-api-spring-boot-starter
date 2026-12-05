// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * What a tool said about one result. SARIF lets a result carry the text, or name a text its tool's rule keeps and
 * give the words to put into it.
 */
final class SarifMessage {

    private static final int MAXIMUM_LENGTH = 500;
    private static final String NONE = "The tool gave no message.";
    // "{0}" takes the first argument; a doubled brace stands for the brace itself.
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d{1,3})}|\\{\\{|}}");

    private SarifMessage() {}

    static String of(JsonNode result, JsonNode rule) {
        JsonNode message = result.path("message");
        String text = message.path("text").stringValue("");
        String said = text.isBlank() ? lookedUp(message, rule) : text;
        return shortened(said.strip().replaceAll("\\s+", " "));
    }

    private static String lookedUp(JsonNode message, JsonNode rule) {
        String template = rule.path("messageStrings").path(message.path("id").stringValue("")).path("text")
                .stringValue("");
        if (template.isBlank()) {
            return rule.path("shortDescription").path("text").stringValue(NONE);
        }
        return PLACEHOLDER.matcher(template)
                .replaceAll(found -> Matcher.quoteReplacement(filled(found, message.path("arguments"))));
    }

    private static String filled(MatchResult found, JsonNode arguments) {
        if (found.group(1) == null) {
            return found.group().substring(1);
        }
        return arguments.path(Integer.parseInt(found.group(1))).stringValue(found.group());
    }

    // Never between the two halves of a character such as an emoji, which would leave text that cannot be written out.
    private static String shortened(String text) {
        if (text.length() <= MAXIMUM_LENGTH) {
            return text;
        }
        int end = Character.isHighSurrogate(text.charAt(MAXIMUM_LENGTH - 1)) ? MAXIMUM_LENGTH - 1 : MAXIMUM_LENGTH;
        return text.substring(0, end) + "…";
    }
}
