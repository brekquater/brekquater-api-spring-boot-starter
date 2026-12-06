// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The shared request bodies, responses and parameters that the document's paths use, each by its location and in name
 * order. The schema and example walks read each one once, where it is written, however often it is used.
 */
final class SharedDefinitions {

    private static final JsonPointer COMPONENTS_ROOT = JsonPointer.root().append("components");
    private static final String CONTENT = "content";

    private final OpenAPI openApi;
    private final Components components;

    private SharedDefinitions(OpenAPI openApi) {
        this.openApi = openApi;
        this.components = Components.of(openApi);
    }

    static SharedDefinitions of(OpenAPI openApi) {
        return new SharedDefinitions(openApi);
    }

    /** Returns the content of every used shared request body, then of every used shared response. */
    Map<JsonPointer, Content> contents() {
        Map<JsonPointer, Content> contents = new LinkedHashMap<>();
        names(operations().map(Operation::getRequestBody).filter(Objects::nonNull)
                .flatMap(use -> components.sharedName(use).stream()))
                .forEach(name -> contents.put(
                        at("requestBodies", name).append(CONTENT), components.shared(name).getContent()));
        names(operations().flatMap(SharedDefinitions::responsesOf)
                .flatMap(use -> components.sharedName(use).stream()))
                .forEach(name -> contents.put(
                        at("responses", name).append(CONTENT), components.sharedResponse(name).getContent()));
        return contents;
    }

    Map<JsonPointer, Parameter> parameters() {
        Map<JsonPointer, Parameter> parameters = new LinkedHashMap<>();
        Function<List<Parameter>, Stream<Parameter>> declared =
                list -> Optional.ofNullable(list).stream().flatMap(Collection::stream).filter(Objects::nonNull);
        Stream<Parameter> uses = Stream.concat(
                OperationIndex.sortedPaths(openApi).values().stream()
                        .flatMap(item -> declared.apply(item.getParameters())),
                operations().flatMap(operation -> declared.apply(operation.getParameters())));
        names(uses.flatMap(use -> components.sharedName(use).stream()))
                .forEach(name -> parameters.put(at("parameters", name), components.sharedParameter(name)));
        return parameters;
    }

    private Stream<Operation> operations() {
        return OperationIndex.sources(openApi).map(OperationSource::operation);
    }

    private static Stream<io.swagger.v3.oas.models.responses.ApiResponse> responsesOf(Operation operation) {
        return Optional.ofNullable(operation.getResponses()).stream()
                .flatMap(responses -> responses.values().stream())
                .filter(Objects::nonNull);
    }

    private static List<String> names(Stream<String> uses) {
        return uses.distinct().sorted().toList();
    }

    private static JsonPointer at(String kind, String name) {
        return COMPONENTS_ROOT.append(kind).append(name);
    }
}
