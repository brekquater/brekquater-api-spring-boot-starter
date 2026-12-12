// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OlderConstructorsTest {

    private static final JsonPointer ROOT = JsonPointer.root();

    @Test
    void buildsViewsAsCustomRulesWrittenForTheLastReleaseDo() {
        ApiSchemaProperties properties = new ApiSchemaProperties(Set.of("id"), Set.of(), true, Optional.empty());
        ApiSchemaShape shape = new ApiSchemaShape(
                Set.of("array"), Optional.empty(), List.of(), true, properties, Optional.of(1), Optional.empty());
        ApiMediaType mediaType = new ApiMediaType("application/json", ROOT, Optional.empty(), false, Set.of("id"));
        ApiParameter parameter = new ApiParameter("size", "query", Optional.of("Page size"));

        assertThat(properties.readOnly()).isEmpty();
        assertThat(shape.boundedBelow() || shape.boundedAbove()).isFalse();
        assertThat(mediaType.readOnlyProperties()).isEmpty();
        assertThat(parameter.boundedAbove()).isFalse();
    }
}
