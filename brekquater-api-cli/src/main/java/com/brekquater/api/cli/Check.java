// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import com.brekquater.api.rules.AssessmentContext;
import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleEngine;
import com.brekquater.api.rules.RuleRegistry;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.openapi.ApiDocument;
import com.brekquater.api.rules.report.FindingGroups;
import com.brekquater.api.rules.report.OperationNames;
import com.brekquater.api.rules.scoring.Score;
import com.brekquater.api.rules.scoring.ScoreCalculator;
import com.brekquater.api.rules.scoring.ScoringPolicy;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** One run of the rules over one document, printed for a reader who has to fix what it finds. */
final class Check {

    /** The check passed, or found nothing serious enough to fail it. */
    static final int PASSED = 0;

    /** Findings of the {@code --fail-on} severity or worse were found, or the check was incomplete. */
    static final int FAILED = 1;

    /** The arguments were wrong or the document could not be read, so nothing was checked. */
    static final int NOT_CHECKED = 2;

    private final Arguments arguments;
    private final PrintStream out;
    private final PrintStream err;

    Check(Arguments arguments, PrintStream out, PrintStream err) {
        this.arguments = arguments;
        this.out = out;
        this.err = err;
    }

    /** Checks the document the arguments name with every rule on the class path, and returns the exit status. */
    static int run(List<String> arguments, PrintStream out, PrintStream err) {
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

    /** Runs these rules and returns the exit status. */
    int run(RuleRegistry rules) {
        Optional<ApiDocument> document = read();
        if (document.isEmpty()) {
            return NOT_CHECKED;
        }
        AssessmentResult result = new RuleEngine(rules)
                .assess(AssessmentContext.of(document.get().context()));
        print(result, OperationNames.of(document.get().context()));
        return verdict(result);
    }

    private Optional<ApiDocument> read() {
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

    private void print(AssessmentResult result, OperationNames names) {
        out.println("API assessment: " + describe(ScoreCalculator.riskWeighted(ScoringPolicy.defaults()).score(result))
                + ".");
        FindingGroups.of(result.findings())
                .forEach(group -> FindingGroups.lines(group, finding -> false, names).forEach(out::println));
        result.failedRules().forEach(
                failed -> err.println(failed.ruleId() + " failed with " + failed.error() + " and was left out."));
    }

    private int verdict(AssessmentResult result) {
        if (arguments.failOn().isEmpty()) {
            return PASSED;
        }
        Optional<String> gap = gap(result);
        gap.ifPresent(reason -> err.println("The check is incomplete, so it cannot pass: " + reason));
        List<Finding> failing = result.findings().stream().filter(this::fails).toList();
        if (!failing.isEmpty()) {
            err.println("Findings of severity " + arguments.failOn().get() + " or worse: " + failing.size() + " ("
                    + byRule(failing) + "). Each rule's fix is printed above.");
        }
        return gap.isEmpty() && failing.isEmpty() ? PASSED : FAILED;
    }

    // A document with no operations, or a rule that crashed, would otherwise look like an API with nothing wrong.
    private static Optional<String> gap(AssessmentResult result) {
        if (result.document().map(document -> document.operationCount() == 0).orElse(true)) {
            return Optional.of("the OpenAPI document has no operations.");
        }
        return result.failedRules().isEmpty() ? Optional.empty() : Optional.of("some rules failed to run.");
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

    private static String describe(Score score) {
        return score.grade()
                .map(grade -> "score " + score.overall().orElseThrow() + " of 100, grade " + grade)
                .orElse("no score");
    }
}
