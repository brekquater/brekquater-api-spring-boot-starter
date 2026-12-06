// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiPath;
import com.brekquater.api.rules.Explanation;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * BQ-NAM-009: path parameters have a resource name between them. {@code /orders/{year}/{month}} and
 * {@code /orders/{a}-{b}} do not say what each value identifies.
 */
public final class PathParametersAreSeparated extends PathRule {

    private static final Pattern WHOLE_TEMPLATE = Pattern.compile("\\{[^{}]+}");

    private static final Explanation ADJACENT = new Explanation(
            "The path has path parameters with no resource name between them.",
            "Name what each value identifies, for example /orders/{orderId}/items/{itemId} instead of "
                    + "/orders/{orderId}/{itemId}.");

    @Override
    public String id() {
        return "BQ-NAM-009";
    }

    @Override
    protected Optional<Explanation> check(ApiPath path) {
        List<String> segments = List.of(path.path().split("/"));
        boolean sharedSegment = segments.stream().anyMatch(PathParametersAreSeparated::hasTwoTemplates);
        return sharedSegment || hasAdjacentTemplates(segments) ? Optional.of(ADJACENT) : Optional.empty();
    }

    private static boolean hasAdjacentTemplates(List<String> segments) {
        return IntStream.range(1, segments.size())
                .anyMatch(index -> isTemplate(segments.get(index)) && isTemplate(segments.get(index - 1)));
    }

    private static boolean hasTwoTemplates(String segment) {
        return segment.indexOf('{') != segment.lastIndexOf('{');
    }

    private static boolean isTemplate(String segment) {
        return WHOLE_TEMPLATE.matcher(segment).matches();
    }
}
