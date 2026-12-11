// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import java.util.List;

/**
 * Checks an OpenAPI file from the command line, for builds that are not Maven, commit hooks and coding agents. It
 * prints each rule's fix once with the places that need it, and its exit status says whether the check passed.
 */
public final class BrekquaterApiCli {

    private BrekquaterApiCli() {}

    /** Runs the check and exits with its status. */
    public static void main(String[] arguments) {
        silenceDependencyLogging();
        System.exit(Check.run(List.of(arguments), System.out, System.err));
    }

    // The schema validator logs through SLF4J, and without a provider SLF4J warns on every run. Its own no-op provider
    // keeps the output to findings, which is what a reader, or an agent paying per token, came for.
    private static void silenceDependencyLogging() {
        System.setProperty("slf4j.internal.verbosity", "WARN");
        System.setProperty("slf4j.provider", "org.slf4j.helpers.NOP_FallbackServiceProvider");
    }
}
