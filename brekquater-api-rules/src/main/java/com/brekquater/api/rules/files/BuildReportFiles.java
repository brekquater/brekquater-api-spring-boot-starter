// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.files;

import com.brekquater.api.rules.ApiChanges;
import com.brekquater.api.rules.BuildReport;
import com.brekquater.api.rules.BuildReports;
import com.brekquater.api.rules.Coverage;
import com.brekquater.api.rules.ReportFile;
import com.brekquater.api.rules.ReportStatus;
import com.brekquater.api.rules.StaticAnalysis;
import com.brekquater.api.rules.TestResults;
import com.brekquater.api.rules.Vulnerabilities;
import com.brekquater.api.rules.evidence.JacocoXmlReport;
import com.brekquater.api.rules.evidence.JunitXmlReport;
import com.brekquater.api.rules.evidence.SarifLog;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.evidence.VulnerabilityReport;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Finds the build reports on disk and reads them. Reports are named by file name only, and no absolute path leaves
 * this class, so what it returns and warns about reveals nothing about the machine's layout. Static analysis results
 * do say where in the project's code each problem is.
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
        return Stream.of(locations.coverage().stream(), testReports().paths().stream(),
                        vulnerabilityReport().stream(), locations.baseline().stream(),
                        analysisReports().paths().stream())
                .flatMap(Function.identity())
                .map(StampedFile::of)
                .flatMap(Optional::stream)
                .map(StampedFile::fingerprint)
                .collect(Collectors.joining("|"));
    }

    /** Returns the coverage, test result, vulnerability and static analysis reports. */
    public BuildReports read() {
        return new BuildReports(coverage(), testResults(), vulnerabilities()).withStaticAnalysis(staticAnalysis());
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
        return readTogether(testReports(), files -> Optional.of(files.stream()
                .map(file -> parse(file, JunitXmlReport::read))
                .reduce(TestResults.none(), TestResults::plus)));
    }

    private BuildReport<StaticAnalysis> staticAnalysis() {
        return readTogether(analysisReports(), this::scans);
    }

    private Optional<StaticAnalysis> scans(List<StampedFile> files) {
        Path project = locations.staticAnalysis().projectDirectory();
        Optional<StaticAnalysis> scans = files.stream()
                .map(file -> parse(file, input -> SarifLog.read(input, project)))
                .flatMap(Optional::stream)
                .reduce(StaticAnalysis::plus);
        if (scans.isEmpty()) {
            warnings.accept("No static analysis report holds a scan, so the static analysis rules are skipped.");
        }
        return scans;
    }

    // Several files make one report, so one that cannot be used makes all of them unreadable: a partial picture
    // could pass a rule that the missing part would fail.
    private <T> BuildReport<T> readTogether(ReportFileSet reports, Function<List<StampedFile>, Optional<T>> reader) {
        List<StampedFile> files = reports.files();
        if (files.isEmpty()) {
            return BuildReport.missing();
        }
        ReportFile combined = reports.combined(files);
        try {
            return reader.apply(files)
                    .map(content -> BuildReport.read(content, combined))
                    .orElse(BuildReport.missing());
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

    private ReportFileSet testReports() {
        return new ReportFileSet(locations.testResults(), BuildReportFiles::isTestReport);
    }

    private ReportFileSet analysisReports() {
        return new ReportFileSet(locations.staticAnalysis().reports(), BuildReportFiles::isSarifReport);
    }

    private static boolean isTestReport(String name) {
        return name.startsWith(TEST_REPORT_PREFIX) && name.endsWith(TEST_REPORT_SUFFIX);
    }

    private static boolean isSarifReport(String name) {
        return name.endsWith(".sarif") || name.endsWith(".sarif.json");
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
