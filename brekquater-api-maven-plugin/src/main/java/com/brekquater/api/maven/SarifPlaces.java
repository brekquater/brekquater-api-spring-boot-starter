// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Says which file and line a finding is shown on. Findings about the API point into the OpenAPI file. The rest, about
 * tests, coverage and dependencies, have no place there, so they point at the project's POM.
 */
final class SarifPlaces {

    private static final Set<RuleInput> IN_DOCUMENT = Set.of(RuleInput.OPENAPI, RuleInput.BASELINE);

    private final String documentUri;
    private final String pomUri;
    private final DocumentLines lines;

    private SarifPlaces(String documentUri, String pomUri, DocumentLines lines) {
        this.documentUri = documentUri;
        this.pomUri = pomUri;
        this.lines = lines;
    }

    /** Places findings in a project whose OpenAPI file is {@code document} and whose POM is {@code pom}. */
    static SarifPlaces of(Path document, Path pom, Consumer<String> warnings) throws IOException {
        Path root = repositoryRoot(pom.toAbsolutePath().getParent());
        return new SarifPlaces(
                relative(root, document), relative(root, pom), DocumentLines.of(document, warnings));
    }

    /**
     * Returns the {@code pom.xml} in the project directory, or {@code buildFile} when there is none. Plugins such as
     * flatten-maven-plugin make Maven build from a generated POM, which the repository does not have.
     */
    static Path committedPom(Path projectDirectory, Path buildFile) {
        Path pom = projectDirectory.resolve("pom.xml");
        return Files.isRegularFile(pom) ? pom : buildFile;
    }

    Place of(Finding finding) {
        return IN_DOCUMENT.contains(finding.evidence().source())
                ? new Place(documentUri, lines.lineOf(finding.evidence().location()))
                : new Place(pomUri, 1);
    }

    // GitHub reads paths from the root of the repository, which in a multi-module build is above the module.
    private static Path repositoryRoot(Path project) {
        for (Path directory = project; directory != null; directory = directory.getParent()) {
            if (Files.exists(directory.resolve(".git"))) {
                return directory;
            }
        }
        return project;
    }

    // A file outside the root keeps its absolute address.
    private static String relative(Path root, Path file) {
        URI base = root.toAbsolutePath().normalize().toUri();
        String text = base.toString().endsWith("/") ? base.toString() : base + "/";
        return URI.create(text).relativize(file.toAbsolutePath().normalize().toUri()).toASCIIString();
    }

    /**
     * A line of a file.
     *
     * @param uri the file, relative to the repository's root
     * @param line the line, counted from 1
     */
    record Place(String uri, int line) {}
}
