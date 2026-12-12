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
 */
public record ApiParameter(String name, String location, Optional<String> description, boolean boundedAbove) {

    private static final String QUERY = "query";

    public ApiParameter {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(description, "description");
    }

    /** Creates a parameter whose schema declares no largest value. */
    public ApiParameter(String name, String location, Optional<String> description) {
        this(name, location, description, false);
    }

    /** Creates a parameter without a description. */
    public ApiParameter(String name, String location) {
        this(name, location, Optional.empty());
    }

    public boolean inQuery() {
        return QUERY.equals(location);
    }
}
