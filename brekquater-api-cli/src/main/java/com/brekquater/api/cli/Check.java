// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import com.brekquater.api.rules.RuleEngine;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.RuleOutcome;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.AcceptedFindings;
import com.brekquater.api.rules.report.FindingKey;
import com.brekquater.api.rules.report.FindingKeys;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** One run of the rules over one document, which then either judges the findings or accepts them. */
final class Check {

    /** The check passed, or found nothing serious enough to fail it. */
    static final int PASSED = 0;

    /** Findings of the {@code --fail-on} severity or worse were found, or the check was incomplete. */
    static final int FAILED = 1;

    /** The arguments were wrong or a file could not be read or written, so nothing was checked. */
    static final int NOT_CHECKED = 2;

    private static final String HELP = "--help";
    private static final String SHORT_HELP = "-h";
    private static final String VERSION = "--version";
    // The version is in the jar's manifest, which classes run from a directory, as in tests, do not have.
    private static final String UNPACKAGED = "unpackaged";

    private final Arguments arguments;
    private final PrintStream out;
    private final PrintStream err;

    Check(Arguments arguments, PrintStream out, PrintStream err) {
        this.arguments = arguments;
        this.out = out;
        this.err = err;
    }

    /** What one assessment found, and which of it the project has accepted. */
    record Found(ApiDocument document, AssessmentResult result, FindingKeys keys, AcceptedFindings accepted) {

        boolean isAccepted(Finding finding) {
            return accepted.covers(keys.of(finding));
        }

        List<FindingKey> allKeys() {
            return result.findings().stream().map(keys::of).toList();
        }

        /** Tells whether a rule ran, so that its accepted entries can be judged. */
        Predicate<String> ran() {
            Set<String> ids = result.outcomes().stream().map(RuleOutcome::ruleId).collect(Collectors.toSet());
            return ids::contains;
        }
    }

    /** Checks the document the arguments name with the rules on the class path, and returns the exit status. */
    static int run(List<String> arguments, PrintStream out, PrintStream err) {
        if (arguments.equals(List.of(HELP)) || arguments.equals(List.of(SHORT_HELP))) {
            out.println(Arguments.USAGE);
            out.println("Options are explained at https://starter.brekquater.com/api/cli");
            return PASSED;
        }
        if (arguments.equals(List.of(VERSION))) {
            out.println("brekquater-api-cli " + version());
            return PASSED;
        }
        Arguments parsed;
        try {
            parsed = Arguments.parse(arguments);
        } catch (IllegalArgumentException mistake) {
            err.println(mistake.getMessage());
            err.println(Arguments.USAGE);
            return NOT_CHECKED;
        }
        return new Check(parsed, out, err).run(RuleRegistry.fromServiceLoader());
    }

    /** Runs these rules, less the disabled ones, and returns the exit status. */
    int run(RuleRegistry rules) {
        Set<String> unknown = rules.unknown(arguments.disabled());
        if (!unknown.isEmpty()) {
            err.println("No rule has the ID " + String.join(", ", unknown) + ".");
            return NOT_CHECKED;
        }
        return read().flatMap(document -> assess(document, rules))
                .map(this::conclude)
                .orElse(NOT_CHECKED);
    }

    private static String version() {
        return Optional.ofNullable(Check.class.getPackage().getImplementationVersion()).orElse(UNPACKAGED);
    }

    private Optional<ApiDocument> read() {
        if (Files.isDirectory(arguments.document())) {
            err.println(arguments.document() + " is a directory; give the OpenAPI file in it.");
            return Optional.empty();
        }
        if (!Files.isRegularFile(arguments.document())) {
            err.println("There is no OpenAPI document at " + arguments.document() + ".");
            return Optional.empty();
        }
        try (InputStream input = Files.newInputStream(arguments.document())) {
            return Optional.of(ApiDocument.read(input));
        } catch (UnreadableReportException | IOException unread) {
            err.println(arguments.document() + " could not be read. " + unread.getMessage());
            return Optional.empty();
        }
    }

    private Optional<Found> assess(ApiDocument document, RuleRegistry rules) {
        AssessmentResult result = new RuleEngine(rules.without(arguments.disabled()))
                .assess(AssessmentContext.of(document.context()));
        Set<String> codeRules = rules.rules().stream()
                .filter(rule -> rule.input() == RuleInput.STATIC_ANALYSIS)
                .map(Rule::id)
                .collect(Collectors.toSet());
        try {
            AcceptedFindings accepted = AcceptedFindings.read(arguments.baseline().file(), codeRules::contains);
            return Optional.of(
                    new Found(document, result, FindingKeys.of(result.findings(), document), accepted));
        } catch (IOException unread) {
            err.println(arguments.baseline().file() + " could not be read. " + unread.getMessage());
            return Optional.empty();
        }
    }

    private int conclude(Found found) {
        if (arguments.baseline().write()) {
            return accept(found);
        }
        new Printout(out, err).print(found, arguments.baseline().newOnly());
        return verdict(found);
    }

    // A partial run would accept less than the project has, and a later check would fail on the rest.
    private int accept(Found found) {
        Optional<String> gap = gap(found.result());
        if (gap.isPresent()) {
            err.println("Nothing was written, because the check is incomplete: " + gap.get());
            return FAILED;
        }
        AcceptedFindings accepted = found.accepted().replacedBy(found.allKeys(), found.ran());
        try {
            accepted.write(arguments.baseline().file());
        } catch (IOException unwritten) {
            err.println(arguments.baseline().file() + " could not be written. " + unwritten.getMessage());
            return NOT_CHECKED;
        }
        out.println("Accepted findings: " + accepted.size() + ". Written to " + arguments.baseline().file()
                + "; commit it.");
        return PASSED;
    }

    private int verdict(Found found) {
        if (arguments.failOn().isEmpty()) {
            return PASSED;
        }
        if (empty(found.result())) {
            err.println("Warning: the OpenAPI document has no operations, so no operation was checked.");
        }
        Optional<String> gap = crashed(found.result()).or(() -> unchecked(found.result()));
        gap.ifPresent(reason -> err.println("The check is incomplete, so it cannot pass: " + reason));
        List<Finding> failing = found.result().findings().stream()
                .filter(finding -> fails(finding) && !found.isAccepted(finding))
                .toList();
        if (!failing.isEmpty()) {
            err.println("Findings of severity " + arguments.failOn().get() + " or worse: " + failing.size() + " ("
                    + byRule(failing) + "). Each rule's fix is printed above.");
        }
        return gap.isEmpty() && failing.isEmpty() ? PASSED : FAILED;
    }

    // Refuses --accept only: replacing the accepted findings from a document with no operations would drop them all.
    // A check passes such a document with a warning, because a new API has none yet.
    private static Optional<String> gap(AssessmentResult result) {
        return empty(result) ? Optional.of("the OpenAPI document has no operations.") : crashed(result);
    }

    private static boolean empty(AssessmentResult result) {
        return result.document().map(document -> document.operationCount() == 0).orElse(true);
    }

    // A rule that crashed would otherwise look like an API with nothing wrong.
    private static Optional<String> crashed(AssessmentResult result) {
        return result.failedRules().isEmpty() ? Optional.empty() : Optional.of("some rules failed to run.");
    }

    // Not a reason to refuse --accept: an operation that was never checked has no accepted findings to lose.
    private static Optional<String> unchecked(AssessmentResult result) {
        boolean complete = result.document()
                .map(document -> document.uncheckedOperations().isEmpty())
                .orElse(true);
        return complete ? Optional.empty() : Optional.of("some operations are not checked.");
    }

    private boolean fails(Finding finding) {
        return finding.severity().compareTo(arguments.failOn().orElseThrow()) <= 0;
    }

    private static String byRule(List<Finding> findings) {
        return findings.stream()
                .collect(Collectors.groupingBy(Finding::ruleId, TreeMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(entry -> entry.getKey() + " x" + entry.getValue())
                .collect(Collectors.joining(", "));
    }
}
