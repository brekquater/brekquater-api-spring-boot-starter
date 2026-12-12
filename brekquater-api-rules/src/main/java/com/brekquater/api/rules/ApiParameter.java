// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.Objects;
import java.util.Optional;

/**
 * One parameter of an operation.
 *
 * @param name the parameter name
 * @param location where the parameter is sent: {@code query}, {@code path}, {@code header} or {@code cookie}
 * @param description what the parameter means, if the document says
 * @param boundedAbove whether its schema declares a largest value
 * @param pointer where the parameter is written: under the operation, or under its path when inherited; the root
 *     when unknown
 */
public record ApiParameter(
        String name, String location, Optional<String> description, boolean boundedAbove, JsonPointer pointer) {

    private static final String QUERY = "query";
    private static final String PATH = "path";

    public ApiParameter {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(pointer, "pointer");
    }

    /** Creates a parameter whose schema declares no largest value, at an unknown place. */
    public ApiParameter(String name, String location, Optional<String> description) {
        this(name, location, description, false, JsonPointer.root());
    }

    /** Creates a parameter without a description. */
    public ApiParameter(String name, String location) {
        this(name, location, Optional.empty());
    }

    public boolean inQuery() {
        return QUERY.equals(location);
    }

    public boolean inPath() {
        return PATH.equals(location);
    }
}
