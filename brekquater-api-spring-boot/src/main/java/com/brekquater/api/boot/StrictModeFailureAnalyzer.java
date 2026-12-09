// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.report.FindingGroups;
import com.brekquater.api.rules.report.OperationNames;
import java.util.List;
import java.util.stream.Collectors;
import org.jspecify.annotations.NullMarked;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/** Explains a startup that strict mode stopped: which blockers were found, where, and how to proceed. */
@NullMarked
final class StrictModeFailureAnalyzer extends AbstractFailureAnalyzer<StrictModeViolationException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, StrictModeViolationException cause) {
        List<Finding> blockers = cause.blockers();
        String description = "Strict mode (brekquater.api.strict=true) found " + blockers.size()
                + " blocker finding(s):" + System.lineSeparator() + listed(blockers, cause.names());
        String action = "Apply the fix of each blocker. Or suppress a finding on its operation with "
                + "x-brekquater-ignore, or turn strict mode off with brekquater.api.strict=false.";
        return new FailureAnalysis(description, action, cause);
    }

    // Each rule once with its fix and page, then the operations it names, so the fix is not repeated per place.
    private static String listed(List<Finding> blockers, OperationNames names) {
        return FindingGroups.of(blockers).stream()
                .flatMap(group -> FindingGroups.lines(group, finding -> false, names).stream())
                .collect(Collectors.joining(System.lineSeparator()));
    }
}
