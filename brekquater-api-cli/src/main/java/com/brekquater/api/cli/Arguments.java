// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import com.brekquater.api.rules.Severity;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the command line asks for.
 *
 * @param document the OpenAPI file to check
 * @param failOn the least serious finding that fails the check, or empty when findings are only reported
 * @param disabled the IDs of the rules not to run
 * @param baseline what to do with accepted findings
 */
record Arguments(Path document, Optional<Severity> failOn, Set<String> disabled, Baseline baseline) {

    static final String USAGE = "Usage: java -jar brekquater-api-cli.jar <openapi.json|openapi.yaml>"
            + " [--fail-on NONE|BLOCKER|MAJOR|MINOR] [--disable BQ-XXX-001,...] [--accepted <file>] [--accept]"
            + " [--new-only]";

    private static final String FAIL_ON = "--fail-on";
    private static final String DISABLE = "--disable";
    private static final String ACCEPTED = "--accepted";
    private static final String ACCEPT = "--accept";
    private static final String NEW_ONLY = "--new-only";
    private static final Set<String> VALUED = Set.of(FAIL_ON, DISABLE, ACCEPTED);
    private static final Set<String> FLAGS = Set.of(ACCEPT, NEW_ONLY);
    private static final String ACCEPTED_FILE = "brekquater-accepted.json";

    /**
     * The findings the project has accepted.
     *
     * @param file where they are listed, which need not exist
     * @param write whether to accept everything found now instead of checking
     * @param newOnly whether to print only the findings that are not accepted
     */
    record Baseline(Path file, boolean write, boolean newOnly) {}

    /**
     * Reads the arguments.
     *
     * @throws IllegalArgumentException saying what is wrong with them
     */
    static Arguments parse(List<String> arguments) {
        if (arguments.isEmpty() || arguments.get(0).startsWith("-")) {
            throw new IllegalArgumentException("Give the OpenAPI file first, then any options.");
        }
        Map<String, String> options = options(arguments.subList(1, arguments.size()));
        return new Arguments(
                Path.of(arguments.get(0)),
                Optional.ofNullable(options.get(FAIL_ON)).flatMap(Arguments::failOn),
                ruleIds(options.getOrDefault(DISABLE, "")),
                new Baseline(
                        Path.of(options.getOrDefault(ACCEPTED, ACCEPTED_FILE)),
                        options.containsKey(ACCEPT),
                        options.containsKey(NEW_ONLY)));
    }

    private static Map<String, String> options(List<String> words) {
        Map<String, String> options = new HashMap<>();
        Iterator<String> rest = words.iterator();
        while (rest.hasNext()) {
            String name = rest.next();
            if (FLAGS.contains(name)) {
                options.put(name, "");
            } else if (VALUED.contains(name) && rest.hasNext()) {
                options.put(name, rest.next());
            } else {
                throw new IllegalArgumentException("Unknown option, or an option without its value: " + name + ".");
            }
        }
        return options;
    }

    private static Set<String> ruleIds(String list) {
        return Stream.of(list.split(",")).map(String::strip).filter(id -> !id.isEmpty()).collect(Collectors.toSet());
    }

    private static Optional<Severity> failOn(String value) {
        String severity = value.toUpperCase(Locale.ROOT);
        if (severity.equals("NONE")) {
            return Optional.empty();
        }
        if (!List.of("BLOCKER", "MAJOR", "MINOR").contains(severity)) {
            throw new IllegalArgumentException(FAIL_ON + " takes NONE, BLOCKER, MAJOR or MINOR, not " + value + ".");
        }
        return Optional.of(Severity.valueOf(severity));
    }
}
