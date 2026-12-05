// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Where to look for static analysis reports.
 *
 * @param reports SARIF files, or directories whose {@code *.sarif} and {@code *.sarif.json} files are all read
 * @param projectDirectory the directory the reported file paths are shown relative to
 */
public record StaticAnalysisLocations(List<Path> reports, Path projectDirectory) {

    /** Looks nowhere, so that no static analysis report is ever found. */
    public static final StaticAnalysisLocations NONE = new StaticAnalysisLocations(List.of(), Path.of(""));

    public StaticAnalysisLocations {
        reports = List.copyOf(reports);
        Objects.requireNonNull(projectDirectory, "projectDirectory");
    }
}
