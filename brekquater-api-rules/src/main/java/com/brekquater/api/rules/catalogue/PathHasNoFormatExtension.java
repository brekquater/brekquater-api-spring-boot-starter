// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiPath;
import com.brekquater.api.rules.Explanation;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * BQ-NAM-008: no path segment ends in a format extension such as {@code .json}. The format of a representation is
 * negotiated with the {@code Accept} header, so one resource keeps one URL.
 */
public final class PathHasNoFormatExtension extends PathRule {

    // Files such as /.well-known/jwks.json have names that standards fix.
    private static final String WELL_KNOWN = "/.well-known/";
    private static final Set<String> EXTENSIONS = Set.of(".json", ".xml", ".csv", ".yaml", ".yml", ".html", ".txt", ".pdf");

    @Override
    public String id() {
        return "BQ-NAM-008";
    }

    @Override
    protected Optional<Explanation> check(ApiPath path) {
        if (path.path().startsWith(WELL_KNOWN)) {
            return Optional.empty();
        }
        return Arrays.stream(path.path().split("/"))
                .filter(PathHasNoFormatExtension::hasExtension)
                .findFirst()
                .map(PathHasNoFormatExtension::explain);
    }

    private static boolean hasExtension(String segment) {
        String lower = segment.toLowerCase(Locale.ROOT);
        return EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    private static Explanation explain(String segment) {
        String extension = segment.substring(segment.lastIndexOf('.'));
        return new Explanation(
                "Path segment " + segment + " ends with the format extension " + extension + ".",
                "Drop the extension from the mapping and select the format with produces and the Accept header, for "
                        + "example @GetMapping(path = \"/orders\", produces = \"text/csv\").");
    }
}
