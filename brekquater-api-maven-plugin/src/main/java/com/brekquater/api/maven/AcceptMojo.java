// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.report.AcceptedFindings;
import com.brekquater.api.rules.AssessmentResult;
import com.brekquater.api.rules.Rule;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;

/**
 * Accepts every finding the project has now: it writes them to {@code brekquater-accepted.json}, replacing what was
 * there, so that the check goal fails only for new ones. It runs only when asked for, never as part of a build.
 */
@Mojo(name = "accept", threadSafe = true)
public final class AcceptMojo extends AssessingMojo {

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        RuleSettings settings = ruleSettings();
        ProjectReports reports = projectReports();
        Assessed assessed = assess(settings, reports);
        AssessmentResult result = assessed.assessment().result();
        refuseIncomplete(result, settings, reports);
        AcceptedFindings accepted = AcceptedFindings.of(assessed.keys());
        write(accepted, acceptedPath());
        getLog().info("Accepted findings: " + accepted.size() + ". Written to " + acceptedPath() + "; commit it.");
        ConsoleSummary.notRun(result.skippedRules()).ifPresent(getLog()::warn);
    }

    // A partial assessment would drop accepted findings from the file, or accept less than the project has.
    private static void refuseIncomplete(AssessmentResult result, RuleSettings settings, ProjectReports reports)
            throws MojoFailureException {
        Set<String> every = settings.rules().rules().stream().map(Rule::id).collect(Collectors.toSet());
        List<String> gaps = Stream.of(
                        Gaps.emptyDocument(result),
                        Gaps.in(result, reports.missing(), every::contains).stream(),
                        reports.unscanned(result.reports()).stream())
                .flatMap(sentences -> sentences)
                .toList();
        if (!gaps.isEmpty()) {
            throw new MojoFailureException(
                    "Nothing was written, because the assessment is incomplete: " + String.join(" ", gaps));
        }
    }

    private static void write(AcceptedFindings accepted, Path file) throws MojoExecutionException {
        try {
            accepted.write(file);
        } catch (IOException exception) {
            throw new MojoExecutionException("Writing " + file + " failed.", exception);
        }
    }
}
