// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Turns the {@code responses} of a swagger-models operation into {@link ApiResponse} views, in code order. */
final class Responses {

    private static final String RESPONSES = "responses";
    private static final String CONTENT = "content";

    private Responses() {}

    static List<ApiResponse> of(ApiResponses responses, JsonPointer operation, Components components) {
        Map<String, io.swagger.v3.oas.models.responses.ApiResponse> declared =
                Optional.<Map<String, io.swagger.v3.oas.models.responses.ApiResponse>>ofNullable(responses)
                        .orElse(Map.of());
        JsonPointer pointer = operation.append(RESPONSES);
        return new TreeMap<>(declared)
                .entrySet().stream()
                .filter(entry -> Objects.nonNull(entry.getValue()))
                .map(entry -> response(entry, components, pointer))
                .toList();
    }

    private static ApiResponse response(
            Map.Entry<String, io.swagger.v3.oas.models.responses.ApiResponse> declared,
            Components components,
            JsonPointer responses) {
        String code = declared.getKey();
        io.swagger.v3.oas.models.responses.ApiResponse response = components.resolve(declared.getValue());
        JsonPointer pointer = responses.append(code);
        return new ApiResponse(code, pointer, components.mediaTypes(response.getContent(), pointer.append(CONTENT)));
    }
}
