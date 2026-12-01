// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The title and one-line description of a rule, taken from its documentation page, which the plugin's jar carries so
 * that they are written in one place only.
 *
 * @param title what the rule asks for, starting with its ID
 * @param description what the rule checks
 */
record RulePage(String title, String description) {

    private static final String FOLDER = "/brekquater/rule-pages/";

    /** Returns the page of a rule, or empty for a rule that has none, such as one a project added. */
    static Optional<RulePage> of(String ruleId) {
        try (InputStream page = RulePage.class.getResourceAsStream(FOLDER + ruleId + ".md")) {
            return page == null
                    ? Optional.empty()
                    : parse(new String(page.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static Optional<RulePage> parse(String page) {
        return frontMatter(page, "title")
                .flatMap(title -> frontMatter(page, "description")
                        .map(description -> new RulePage(title, description)));
    }

    private static Optional<String> frontMatter(String page, String name) {
        Matcher line = Pattern.compile("(?m)^" + name + ": \"(.*)\"\\r?$").matcher(page);
        return line.find() ? Optional.of(line.group(1).replace("\\\"", "\"")) : Optional.empty();
    }
}
