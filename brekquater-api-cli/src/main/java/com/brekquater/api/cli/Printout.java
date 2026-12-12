// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.cli;

import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.DocumentSummary;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.report.FindingGroups;
import com.brekquater.api.rules.report.OperationNames;
import com.brekquater.api.rules.scoring.Score;
import com.brekquater.api.rules.scoring.ScoreCalculator;
import com.brekquater.api.rules.scoring.ScoringPolicy;
import java.io.PrintStream;
import java.util.List;

/** Writes what a check found, for a reader who has to fix it. */
record Printout(PrintStream out, PrintStream err) {

    /** Prints the score, then each rule's fix once with its places. */
    void print(Check.Found found, boolean newOnly) {
        AssessmentResult result = found.result();
        out.println("API assessment: " + describe(ScoreCalculator.riskWeighted(ScoringPolicy.defaults()).score(result))
                + ".");
        List<Finding> shown = result.findings().stream()
                .filter(finding -> !newOnly || !found.isAccepted(finding))
                .toList();
        OperationNames names = OperationNames.of(found.document().context());
        FindingGroups.of(shown)
                .forEach(group -> FindingGroups.lines(group, found::isAccepted, names).forEach(out::println));
        accepted(found);
        unchecked(result);
        result.failedRules().forEach(
                failed -> err.println(failed.ruleId() + " failed with " + failed.error() + " and was left out."));
    }

    private void unchecked(AssessmentResult result) {
        result.document()
                .map(DocumentSummary::uncheckedOperations)
                .filter(operations -> !operations.isEmpty())
                .ifPresent(operations -> err.println("Not checked: " + String.join(", ", operations) + "."));
    }

    // Says what changed since the findings were accepted: how much is still there, and how much is gone.
    private void accepted(Check.Found found) {
        if (found.accepted().size() == 0) {
            return;
        }
        long covered = found.result().findings().stream().filter(found::isAccepted).count();
        long notRun = found.accepted().ofRulesThatDidNotRun(found.ran());
        out.println("Accepted findings still there: " + covered + ". Accepted entries that match nothing any more: "
                + found.accepted().unmatchedBy(found.allKeys(), found.ran()) + "."
                + (notRun == 0 ? "" : " Entries of rules the command line does not run, kept as they are: " + notRun + "."));
    }

    private static String describe(Score score) {
        return score.grade()
                .map(grade -> "score " + score.overall().orElseThrow() + " of 100, grade " + grade)
                .orElse("no score");
    }
}
