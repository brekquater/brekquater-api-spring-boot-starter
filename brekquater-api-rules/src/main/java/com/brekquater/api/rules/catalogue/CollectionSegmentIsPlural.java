// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiPath;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BQ-NAM-004: a collection is named in the plural, as in {@code /orders/{id}}. The check looks at the literal segment
 * before each path parameter, and at its last word: it passes when that word ends in {@code s} or is on a short list
 * of plurals that do not. A version segment such as {@code v1} is not a collection, and neither
 * is a lookup such as {@code by-email}. This is a guess from spelling.
 */
public final class CollectionSegmentIsPlural extends OpenApiRule<ApiPath> {

    private static final Set<String> OTHER_PLURALS = Set.of(
            "children", "criteria", "data", "equipment", "feedback", "information", "media", "men", "metadata",
            "people", "series", "species", "women");

    private static final Pattern WORD_BOUNDARY = Pattern.compile("[-_.]|(?<=[a-z0-9])(?=[A-Z])");
    private static final String PARAMETER_START = "{";
    private static final String LOOKUP = "by";

    @Override
    public String id() {
        return "BQ-NAM-004";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }

    @Override
    public Category category() {
        return Category.NAMING;
    }

    @Override
    protected List<ApiPath> targets(OpenApiContext document) {
        return document.paths().stream().filter(path -> !collections(path.path()).isEmpty()).toList();
    }

    @Override
    protected JsonPointer locate(ApiPath path) {
        return path.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiPath path, OpenApiContext document) {
        List<String> singular = collections(path.path()).stream().filter(segment -> !isPlural(segment)).toList();
        return singular.isEmpty() ? Optional.empty() : Optional.of(singularNames(singular));
    }

    // The literal segments that a path parameter follows, which is where a path names one item of a collection.
    private static List<String> collections(String path) {
        String[] segments = path.split("/");
        List<String> collections = new ArrayList<>();
        for (int index = 1; index < segments.length; index++) {
            if (segments[index].startsWith(PARAMETER_START) && isName(segments[index - 1])) {
                collections.add(segments[index - 1]);
            }
        }
        return collections;
    }

    private static boolean isName(String segment) {
        return !segment.isEmpty()
                && !segment.contains(PARAMETER_START)
                && VersionSegment.in(segment).isEmpty()
                && !WORD_BOUNDARY.split(segment, 2)[0].equalsIgnoreCase(LOOKUP);
    }

    private static boolean isPlural(String segment) {
        String[] words = WORD_BOUNDARY.split(segment);
        String last = words.length == 0 ? segment : words[words.length - 1].toLowerCase(Locale.ROOT);
        return last.endsWith("s") || OTHER_PLURALS.contains(last);
    }

    private static Explanation singularNames(List<String> segments) {
        return new Explanation(
                "Path segments " + segments + " name one item where a collection is meant.",
                "Use the plural before an identifier, for example /orders/{id} instead of /order/{id}.");
    }
}
