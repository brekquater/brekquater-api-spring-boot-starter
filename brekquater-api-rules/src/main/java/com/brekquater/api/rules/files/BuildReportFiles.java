// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import com.brekquater.api.rules.ApiChanges;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.Coverage;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.ReportStatus;
import com.brekquater.api.rules.TestResults;
import com.brekquater.api.rules.Vulnerabilities;
import com.brekquater.api.rules.evidence.JacocoXmlReport;
import com.brekquater.api.rules.evidence.JunitXmlReport;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.evidence.VulnerabilityReport;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Finds the build reports on disk and reads them. Only file names ever leave this class: the reports it returns and
 * the warnings it gives never contain a directory, so they reveal nothing about the machine's layout.
 */
public final class BuildReportFiles {

    // Reports and documents share one limit, which only stops a stray file from exhausting memory.
    static final long MAXIMUM_BYTES = ApiDocument.MAXIMUM_BYTES;

    private static final String TEST_REPORT_PREFIX = "TEST-";
    private static final String TEST_REPORT_SUFFIX = ".xml";

    private final ReportLocations locations;
    private final Consumer<String> warnings;

    /**
     * Reads the reports at {@code locations}.
     *
     * @param locations where to look for each report
     * @param warnings is told, in a sentence fit for a log, why a file that was found was not used
     */
    public BuildReportFiles(ReportLocations locations, Consumer<String> warnings) {
        this.locations = Objects.requireNonNull(locations, "locations");
        this.warnings = Objects.requireNonNull(warnings, "warnings");
    }

    /** Returns a value that changes whenever a report appears, disappears or is rewritten; it only reads metadata. */
    public String fingerprint() {
        return Stream.of(locations.coverage().stream(), testReports().stream(), vulnerabilityReport().stream(),
                        locations.baseline().stream())
                .flatMap(Function.identity())
                .map(StampedFile::of)
                .flatMap(Optional::stream)
                .map(StampedFile::fingerprint)
                .collect(Collectors.joining("|"));
    }

    /** Returns the coverage, test result and vulnerability reports. */
    public BuildReports read() {
        return new BuildReports(coverage(), testResults(), vulnerabilities());
    }

    /**
     * Returns how {@code current} differs from the committed OpenAPI document of the last release: missing when there
     * is no such file, unreadable when it cannot be read or compared.
     */
    public BuildReport<ApiChanges> changesSinceBaseline(ApiDocument current) {
        BuildReport<ApiDocument> baseline = baseline();
        if (baseline.status() == ReportStatus.UNREADABLE) {
            return BuildReport.unreadable(baseline.file().orElseThrow());
        }
        return baseline.content()
                .map(previous -> compare(previous, current, baseline.file().orElseThrow()))
                .orElse(BuildReport.missing());
    }

    BuildReport<ApiDocument> baseline() {
        return locations.baseline()
                .flatMap(StampedFile::of)
                .map(file -> readOne(file, ApiDocument::read))
                .orElse(BuildReport.missing());
    }

    // The baseline is the user's file, so a comparison that fails only skips the rules that need it.
    private BuildReport<ApiChanges> compare(ApiDocument previous, ApiDocument current, ReportFile file) {
        try {
            return BuildReport.read(current.changesSince(previous), file);
        } catch (RuntimeException exception) {
            warnings.accept("The baseline document " + file.name() + " could not be compared with the current one ("
                    + exception.getClass().getName() + "), so the BQ-EVO rules are skipped.");
            return BuildReport.unreadable(file);
        }
    }

    private BuildReport<Coverage> coverage() {
        return locations.coverage()
                .flatMap(StampedFile::of)
                .map(file -> readOne(file, JacocoXmlReport::read))
                .orElse(BuildReport.missing());
    }

    private BuildReport<Vulnerabilities> vulnerabilities() {
        return vulnerabilityReport()
                .flatMap(StampedFile::of)
                .map(file -> readOne(file, VulnerabilityReport::read))
                .orElse(BuildReport.missing());
    }

    private BuildReport<TestResults> testResults() {
        List<StampedFile> files = testReports().stream().map(StampedFile::of).flatMap(Optional::stream).toList();
        if (files.isEmpty()) {
            return BuildReport.missing();
        }
        ReportFile combined = new ReportFile(testReportNames(), newest(files));
        try {
            TestResults results = files.stream().map(file -> parse(file, JunitXmlReport::read))
                    .reduce(TestResults.none(), TestResults::plus);
            return BuildReport.read(results, combined);
        } catch (UnusableReport unreadable) {
            return BuildReport.unreadable(combined);
        }
    }

    private <T> BuildReport<T> readOne(StampedFile file, Function<InputStream, T> reader) {
        try {
            return BuildReport.read(parse(file, reader), file.reportFile());
        } catch (UnusableReport unreadable) {
            return BuildReport.unreadable(file.reportFile());
        }
    }

    private <T> T parse(StampedFile file, Function<InputStream, T> reader) {
        if (file.size() > MAXIMUM_BYTES) {
            throw unreadable(file, "It is larger than 50 MB.");
        }
        try (InputStream input = Files.newInputStream(file.path())) {
            return reader.apply(input);
        } catch (UnreadableReportException exception) {
            throw unreadable(file, exception.getMessage());
        } catch (IOException | UncheckedIOException exception) {
            throw unreadable(file, "Reading it failed with " + exception.getClass().getName() + ".");
        }
    }

    private UnusableReport unreadable(StampedFile file, String reason) {
        warnings.accept("The build report " + file.reportFile().name() + " was not used: " + reason
                + " The rules that need it are skipped.");
        return new UnusableReport();
    }

    private Optional<Path> vulnerabilityReport() {
        return locations.vulnerabilities().stream().filter(Files::isRegularFile).findFirst();
    }

    private List<Path> testReports() {
        return locations.testResults().stream().flatMap(BuildReportFiles::testReportsIn).toList();
    }

    // Sorted, so that test results and their failed tests always come out in the same order.
    private static Stream<Path> testReportsIn(Path location) {
        if (!Files.isDirectory(location)) {
            return Stream.of(location).filter(Files::isRegularFile);
        }
        try (Stream<Path> children = Files.list(location)) {
            return children.filter(BuildReportFiles::isTestReport).sorted().toList().stream();
        } catch (IOException exception) {
            return Stream.empty();
        }
    }

    private static boolean isTestReport(Path file) {
        String name = file.getFileName().toString();
        return name.startsWith(TEST_REPORT_PREFIX) && name.endsWith(TEST_REPORT_SUFFIX) && Files.isRegularFile(file);
    }

    private String testReportNames() {
        return locations.testResults().stream()
                .filter(location -> testReportsIn(location).findAny().isPresent())
                .map(location -> location.getFileName().toString())
                .collect(Collectors.joining(", "));
    }

    private static Instant newest(List<StampedFile> files) {
        return files.stream().map(file -> file.reportFile().modifiedAt()).max(Comparator.naturalOrder()).orElseThrow();
    }

    /** Thrown, already logged, when one report cannot be used. */
    private static final class UnusableReport extends RuntimeException {

        @Serial
        private static final long serialVersionUID = 1L;

        UnusableReport() {
            super(null, null, false, false);
        }
    }
}
