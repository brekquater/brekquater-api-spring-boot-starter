// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Rule;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.apache.maven.plugin.MojoFailureException;

/**
 * Decides whether the build passes.
 *
 * @param failOn the least serious finding that fails it
 * @param accepted tells whether a finding was accepted, in which case it does not, whatever its severity
 */
record Gate(FailOn failOn, Predicate<Finding> accepted) {

    boolean fails(Finding finding) {
        return failOn.fails(finding.severity()) && !accepted.test(finding);
    }

    /** Returns the IDs of the rules serious enough to fail the build. */
    Set<String> gatedRules(AssessingMojo.RuleSettings settings) {
        return settings.rules().rules().stream()
                .filter(rule -> failOn.fails(rule.severity()))
                .map(Rule::id)
                .collect(Collectors.toSet());
    }

    private String failingRules(List<Finding> findings) {
        return findings.stream().filter(this::fails)
                .collect(Collectors.groupingBy(Finding::ruleId, TreeMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(entry -> entry.getKey() + " x" + entry.getValue())
                .collect(Collectors.joining(", "));
    }

    void enforce(List<Finding> findings, List<String> gaps) throws MojoFailureException {
        if (failOn == FailOn.NONE) {
            return;
        }
        long failing = findings.stream().filter(this::fails).count();
        if (!gaps.isEmpty()) {
            throw new MojoFailureException("The check is incomplete, so it cannot pass with failOn " + failOn + ": "
                    + String.join(" ", gaps) + " Findings of that severity or worse: " + failing + ".");
        }
        if (failing > 0) {
            throw new MojoFailureException("Findings of severity " + failOn + " or worse: " + failing + " ("
                    + failingRules(findings) + "). Each rule's fix is printed above. Fix them, accept them with the "
                    + "accept goal, or change failOn.");
        }
    }
}
