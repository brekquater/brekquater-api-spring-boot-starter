// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An {@code info.version} as the version rules read it: a release date such as {@code 2026-11-27}, or numbers such
 * as {@code 1.4.0} or {@code v2}. A pre-release label or build part is ignored when versions are compared, so a
 * release candidate stands for the release it leads to.
 *
 * @param dated whether it is a date; a date and a numbered version cannot be compared
 * @param major the major version, or the year of a date
 * @param minor the minor version, or the month
 * @param patch the patch version, or the day
 */
record ApiVersion(boolean dated, int major, int minor, int patch) implements Comparable<ApiVersion> {

    private static final Pattern DATE = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})(-preview)?");
    private static final Pattern NUMBERED =
            Pattern.compile("v?(\\d{1,9})(?:\\.(\\d{1,9}))?(?:\\.(\\d{1,9}))?.*", Pattern.CASE_INSENSITIVE);

    static Optional<ApiVersion> parse(String text) {
        String version = text.strip();
        Matcher date = DATE.matcher(version);
        if (date.matches()) {
            return Optional.of(of(true, date));
        }
        Matcher numbered = NUMBERED.matcher(version);
        return numbered.matches() ? Optional.of(of(false, numbered)) : Optional.empty();
    }

    boolean comparableWith(ApiVersion other) {
        return dated == other.dated;
    }

    @Override
    public int compareTo(ApiVersion other) {
        int byMajor = Integer.compare(major, other.major);
        int byMinor = Integer.compare(minor, other.minor);
        return byMajor != 0 ? byMajor : byMinor != 0 ? byMinor : Integer.compare(patch, other.patch);
    }

    private static ApiVersion of(boolean dated, Matcher groups) {
        return new ApiVersion(dated, number(groups.group(1)), number(groups.group(2)), number(groups.group(3)));
    }

    // A numbered version may leave out its minor and patch numbers.
    private static int number(String digits) {
        return digits == null ? 0 : Integer.parseInt(digits);
    }
}
