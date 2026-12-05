// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import com.brekquater.api.rules.ReportFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Reports of one kind that are read together: the configured files, and the matching files in configured directories.
 *
 * @param locations files and directories, in the order they are configured
 * @param isReport which file names in a directory are reports; a file that is named itself always is one
 */
record ReportFileSet(List<Path> locations, Predicate<String> isReport) {

    // A file that two locations lead to is read once, or its findings would be counted twice.
    List<Path> paths() {
        return locations.stream()
                .flatMap(this::reportsAt)
                .map(path -> path.toAbsolutePath().normalize())
                .distinct()
                .toList();
    }

    List<StampedFile> files() {
        return paths().stream().map(StampedFile::of).flatMap(Optional::stream).toList();
    }

    /** Returns how the reports are shown as one: the names of the locations that hold any, and the newest time. */
    ReportFile combined(List<StampedFile> files) {
        String names = locations.stream()
                .filter(location -> reportsAt(location).findAny().isPresent())
                .map(location -> location.getFileName().toString())
                .collect(Collectors.joining(", "));
        Instant newest = files.stream()
                .map(file -> file.reportFile().modifiedAt())
                .max(Comparator.naturalOrder())
                .orElseThrow();
        return new ReportFile(names, newest);
    }

    // Sorted, so that what is read from a directory always comes out in the same order.
    private Stream<Path> reportsAt(Path location) {
        if (!Files.isDirectory(location)) {
            return Stream.of(location).filter(Files::isRegularFile);
        }
        try (Stream<Path> children = Files.list(location)) {
            return children.filter(this::isReportFile).sorted().toList().stream();
        } catch (IOException exception) {
            return Stream.empty();
        }
    }

    private boolean isReportFile(Path file) {
        return isReport.test(file.getFileName().toString()) && Files.isRegularFile(file);
    }
}
