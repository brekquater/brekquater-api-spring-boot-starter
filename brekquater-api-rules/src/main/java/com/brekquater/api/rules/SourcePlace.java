// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.Comparator;
import java.util.Objects;

/**
 * A place in the code.
 *
 * @param path the file, relative to the project or to a source directory; empty when the tool named no file. Never
 *     an absolute path, so that reports do not show how a machine is laid out.
 * @param line the line, counted from 1; 0 when the tool named none
 */
public record SourcePlace(String path, int line) implements Comparable<SourcePlace> {

    private static final Comparator<SourcePlace> ORDER =
            Comparator.comparing(SourcePlace::path).thenComparingInt(SourcePlace::line);

    public SourcePlace {
        Objects.requireNonNull(path, "path");
        if (line < 0) {
            throw new IllegalArgumentException("line must not be negative: " + line);
        }
    }

    @Override
    public int compareTo(SourcePlace other) {
        return ORDER.compare(this, other);
    }
}
