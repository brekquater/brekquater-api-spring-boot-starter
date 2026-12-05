// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.StaticAnalysis;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads a SARIF 2.1.0 log, the format static analysis tools such as PMD, SpotBugs and Checkstyle write. The log's
 * own runs are left out, so that what the Maven plugin wrote is never read back as another tool's findings.
 */
public final class SarifLog {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final String VERSION = "2.1.0";
    private static final String OWN_TOOL = "Brekquater API";

    private SarifLog() {}

    /**
     * Reads what the tools in a log found. Empty when the log holds no scan, for example when it only describes rules:
     * that is not the same as a scan that found nothing.
     *
     * @param input the log
     * @param projectDirectory the directory file paths are made relative to
     * @throws UnreadableReportException if the file is not a SARIF 2.1.0 log, or a tool says it failed and reports
     *     nothing
     */
    public static Optional<StaticAnalysis> read(InputStream input, Path projectDirectory) {
        SourcePaths paths = SourcePaths.under(projectDirectory);
        List<SarifRun> others = runs(parse(input)).stream()
                .filter(run -> !toolName(run).equals(OWN_TOOL))
                .map(run -> new SarifRun(run, paths))
                .toList();
        List<AnalysisIssue> issues = others.stream().flatMap(run -> issuesOf(run).stream()).toList();
        return others.stream().anyMatch(SarifRun::scanned)
                ? Optional.of(new StaticAnalysis(issues))
                : Optional.empty();
    }

    private static List<JsonNode> runs(JsonNode log) {
        if (!log.path("version").stringValue("").equals(VERSION) || !log.path("runs").isArray()) {
            throw new UnreadableReportException("The file is not a SARIF " + VERSION + " log.");
        }
        return List.copyOf(log.path("runs").values());
    }

    // A tool that crashed and reported nothing would otherwise count as a clean run.
    private static List<AnalysisIssue> issuesOf(SarifRun run) {
        List<AnalysisIssue> issues = run.issues();
        if (issues.isEmpty() && run.failed()) {
            throw new UnreadableReportException("A tool in the file says that it failed, and reports nothing.");
        }
        return issues;
    }

    private static String toolName(JsonNode run) {
        return run.path("tool").path("driver").path("name").stringValue("");
    }

    private static JsonNode parse(InputStream input) {
        try {
            return MAPPER.readTree(input);
        } catch (JacksonException exception) {
            throw new UnreadableReportException("The file is not well-formed JSON.", exception);
        }
    }
}
