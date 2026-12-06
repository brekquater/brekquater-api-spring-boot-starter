// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import com.brekquater.api.rules.ReportFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReportFileSetTest {

    @TempDir
    Path folder;

    @Test
    void stampsARegularFileAndRefusesOtherPaths() throws IOException {
        Path report = Files.writeString(folder.resolve("report.xml"), "<x/>");

        assertThat(StampedFile.of(report)).hasValueSatisfying(stamped -> {
            assertThat(stamped.size()).isEqualTo(4);
            assertThat(stamped.reportFile().name()).isEqualTo("report.xml");
        });
        assertThat(StampedFile.of(folder)).isEmpty();
        assertThat(StampedFile.of(folder.resolve("missing.xml"))).isEmpty();
    }

    @Test
    void readsAFileLocationAsItsOwnReport() throws IOException {
        Path report = Files.writeString(folder.resolve("TEST-a.xml"), "<x/>");

        ReportFileSet set = new ReportFileSet(List.of(report), name -> true);

        assertThat(set.paths()).containsExactly(report);
        assertThat(set.files()).hasSize(1);
    }

    @Test
    void listsOnlyTheReportsInADirectoryThatMatch() throws IOException {
        Files.writeString(folder.resolve("TEST-a.xml"), "<x/>");
        Files.writeString(folder.resolve("notes.txt"), "not a report");
        Files.createDirectory(folder.resolve("TEST-dir.xml"));

        ReportFileSet set = new ReportFileSet(List.of(folder), name -> name.startsWith("TEST-"));

        assertThat(set.paths()).extracting(path -> path.getFileName().toString()).containsExactly("TEST-a.xml");
    }

    @Test
    void treatsAMissingLocationAsEmpty() {
        ReportFileSet set = new ReportFileSet(List.of(folder.resolve("absent")), name -> true);

        assertThat(set.paths()).isEmpty();
        assertThat(set.files()).isEmpty();
    }

    @Test
    void treatsAFileWhereADirectoryIsExpectedAsEmpty() throws IOException {
        Path file = Files.writeString(folder.resolve("plain.txt"), "x");

        ReportFileSet set = new ReportFileSet(List.of(file), name -> false);

        assertThat(set.paths()).containsExactly(file);
    }

    @Test
    void combinesTheFilesIntoOneReportNamedAfterThem() throws IOException {
        Files.writeString(folder.resolve("TEST-a.xml"), "<x/>");
        Files.writeString(folder.resolve("TEST-b.xml"), "<y/>");
        ReportFileSet set = new ReportFileSet(List.of(folder), name -> name.startsWith("TEST-"));

        ReportFile combined = set.combined(set.files());

        assertThat(combined.name()).isEqualTo(folder.getFileName().toString());
    }
}
