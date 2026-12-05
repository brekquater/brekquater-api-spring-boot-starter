// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.Comparator;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Where a finding was observed.
 *
 * @param source the artefact the location refers to
 * @param location the place inside that artefact; a JSON Pointer for {@link RuleInput#OPENAPI}
 */
public record Evidence(RuleInput source, String location) implements Comparable<Evidence> {

    private static final Pattern PLACE_IN_CODE = Pattern.compile("(.*):(\\d{1,10})", Pattern.DOTALL);

    private static final Comparator<Evidence> ORDER = Comparator.comparing(Evidence::source)
            .thenComparing(Evidence::file)
            .thenComparingLong(Evidence::line)
            .thenComparing(Evidence::location);

    public Evidence {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(location, "location");
    }

    /** Returns evidence that points into the OpenAPI document. */
    public static Evidence at(JsonPointer pointer) {
        return new Evidence(RuleInput.OPENAPI, pointer.value());
    }

    // Places in code are ordered by file and then line number: as text, line 10 would come before line 9.
    private String file() {
        Matcher place = PLACE_IN_CODE.matcher(location);
        return source == RuleInput.STATIC_ANALYSIS && place.matches() ? place.group(1) : location;
    }

    private long line() {
        Matcher place = PLACE_IN_CODE.matcher(location);
        return source == RuleInput.STATIC_ANALYSIS && place.matches() ? Long.parseLong(place.group(2)) : 0;
    }

    @Override
    public int compareTo(Evidence other) {
        return ORDER.compare(this, other);
    }
}
