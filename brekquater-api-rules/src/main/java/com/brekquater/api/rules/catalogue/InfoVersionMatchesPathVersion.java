// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiInfo;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * BQ-DOC-014: when every path carries the same major version, the major of {@code info.version} is that version.
 * INFO, because many teams put the release number of the application in {@code info.version}.
 */
public final class InfoVersionMatchesPathVersion extends OpenApiRule<ApiInfo> {

    @Override
    public String id() {
        return "BQ-DOC-014";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.DOCUMENTATION;
    }

    @Override
    protected List<ApiInfo> targets(OpenApiContext document) {
        return infoMajor(document).isPresent() && pathMajor(document).isPresent()
                ? List.of(document.info())
                : List.of();
    }

    @Override
    protected JsonPointer locate(ApiInfo target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiInfo target, OpenApiContext document) {
        int fromInfo = infoMajor(document).orElseThrow();
        int fromPaths = pathMajor(document).orElseThrow();
        if (fromInfo == fromPaths) {
            return Optional.empty();
        }
        return Optional.of(new Explanation(
                "info.version " + target.version().orElseThrow().strip() + " has major version " + fromInfo
                        + ", while every path is version " + fromPaths + ".",
                "Describe the API with a " + fromPaths + ".x.y version, for example new Info().version(\""
                        + fromPaths + ".4.0\"), and keep the application's release number elsewhere."));
    }

    private static OptionalInt infoMajor(OpenApiContext document) {
        return document.info().version()
                .flatMap(ApiVersion::parse)
                .filter(version -> !version.dated())
                .map(version -> OptionalInt.of(version.major()))
                .orElse(OptionalInt.empty());
    }

    // The major of the paths, when they all name the same one.
    private static OptionalInt pathMajor(OpenApiContext document) {
        List<Integer> majors = document.paths().stream()
                .flatMap(path -> VersionSegment.in(path.path()).stream())
                .map(VersionSegment::major)
                .distinct()
                .toList();
        return majors.size() == 1 ? OptionalInt.of(majors.get(0)) : OptionalInt.empty();
    }
}
