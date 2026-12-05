// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Content;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The content of every shared request body that an operation uses, by its location, in name order. The schema and
 * example walks read each one once, where it is written, however many operations use it.
 */
final class SharedRequestBodies {

    private static final JsonPointer BODIES = JsonPointer.root().append("components").append("requestBodies");

    private SharedRequestBodies() {}

    static Map<JsonPointer, Content> usedIn(OpenAPI openApi) {
        Components components = Components.of(openApi);
        Map<JsonPointer, Content> contents = new LinkedHashMap<>();
        OperationIndex.sources(openApi)
                .map(source -> source.operation().getRequestBody())
                .filter(Objects::nonNull)
                .flatMap(use -> components.sharedName(use).stream())
                .distinct()
                .sorted()
                .forEach(name ->
                        contents.put(BODIES.append(name).append("content"), components.shared(name).getContent()));
        return contents;
    }
}
