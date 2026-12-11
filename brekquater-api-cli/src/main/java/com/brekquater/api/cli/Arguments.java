// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import com.brekquater.api.rules.Severity;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What the command line asks for.
 *
 * @param document the OpenAPI file to check
 * @param failOn the least serious finding that fails the check, or empty when findings are only reported
 */
record Arguments(Path document, Optional<Severity> failOn) {

    static final String USAGE = "Usage: java -jar brekquater-api-cli.jar <openapi.json|openapi.yaml>"
            + " [--fail-on NONE|BLOCKER|MAJOR|MINOR]";

    private static final String FAIL_ON = "--fail-on";

    /**
     * Reads the arguments.
     *
     * @throws IllegalArgumentException saying what is wrong with them
     */
    static Arguments parse(List<String> arguments) {
        if (arguments.size() == 1 && !arguments.get(0).startsWith("-")) {
            return new Arguments(Path.of(arguments.get(0)), Optional.empty());
        }
        if (arguments.size() == 3 && arguments.get(1).equals(FAIL_ON)) {
            return new Arguments(Path.of(arguments.get(0)), failOn(arguments.get(2)));
        }
        throw new IllegalArgumentException("Give one OpenAPI file, optionally followed by " + FAIL_ON + ".");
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
