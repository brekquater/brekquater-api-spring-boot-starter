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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * BQ-DOC-011: {@code info.version} is a Semantic Versioning 2.0 version such as {@code 1.4.0}, or a release date
 * such as {@code 2026-11-27}. Tools that compare two versions of the API need a version they can order. A missing
 * version or springdoc's {@code v0} is left to BQ-DOC-004.
 */
public final class InfoVersionIsSemantic extends OpenApiRule<ApiInfo> {

    private static final String PLACEHOLDER = "v0";
    // The grammar of semver.org, one part at a time: a regex with repeating groups can overflow its stack.
    private static final Pattern CORE = Pattern.compile("(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)");
    private static final Pattern PRERELEASE_IDENTIFIER = Pattern.compile("0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*");
    private static final Pattern BUILD_IDENTIFIER = Pattern.compile("[0-9a-zA-Z-]+");
    private static final Pattern DATED = Pattern.compile("\\d{4}-\\d{2}-\\d{2}(-preview)?");

    @Override
    public String id() {
        return "BQ-DOC-011";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.DOCUMENTATION;
    }

    @Override
    protected List<ApiInfo> targets(OpenApiContext document) {
        return document.info().version()
                .filter(version -> !version.isBlank() && !version.strip().equals(PLACEHOLDER))
                .map(version -> List.of(document.info()))
                .orElse(List.of());
    }

    @Override
    protected JsonPointer locate(ApiInfo target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiInfo target, OpenApiContext document) {
        String version = target.version().orElseThrow().strip();
        if (isSemantic(version) || DATED.matcher(version).matches()) {
            return Optional.empty();
        }
        return Optional.of(new Explanation(
                "API version " + version + " is neither MAJOR.MINOR.PATCH nor a date.",
                "Write all three numbers, for example new Info().version(\"1.4.0\"), or feed it from the build with "
                        + "BuildProperties.getVersion()."));
    }

    private static boolean isSemantic(String version) {
        int buildStart = version.indexOf('+');
        String withoutBuild = buildStart < 0 ? version : version.substring(0, buildStart);
        int preReleaseStart = withoutBuild.indexOf('-');
        String core = preReleaseStart < 0 ? withoutBuild : withoutBuild.substring(0, preReleaseStart);
        return CORE.matcher(core).matches()
                && (preReleaseStart < 0
                        || allMatch(withoutBuild.substring(preReleaseStart + 1), PRERELEASE_IDENTIFIER))
                && (buildStart < 0 || allMatch(version.substring(buildStart + 1), BUILD_IDENTIFIER));
    }

    private static boolean allMatch(String dotted, Pattern identifier) {
        return Arrays.stream(dotted.split("\\.", -1)).allMatch(part -> identifier.matcher(part).matches());
    }
}
