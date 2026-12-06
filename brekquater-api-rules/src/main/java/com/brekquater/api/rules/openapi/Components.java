// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Resolves {@code $ref} references to the document's {@code components}. Only one level is followed: components
 * that refer to further components are rare in generated documents, and stopping there makes cycles impossible.
 */
final class Components {

    private static final String PARAMETER_REFERENCE_PREFIX = "#/components/parameters/";
    private static final String RESPONSE_REFERENCE_PREFIX = "#/components/responses/";
    private static final String REQUEST_BODY_REFERENCE_PREFIX = "#/components/requestBodies/";

    private final Map<String, Parameter> parameters;
    private final Map<String, ApiResponse> responses;
    private final Map<String, RequestBody> requestBodies;
    private final MediaTypes mediaTypes;

    private Components(io.swagger.v3.oas.models.Components declared, MediaTypes mediaTypes) {
        this.parameters = Optional.ofNullable(declared.getParameters()).orElse(Map.of());
        this.responses = Optional.ofNullable(declared.getResponses()).orElse(Map.of());
        this.requestBodies = Optional.ofNullable(declared.getRequestBodies()).orElse(Map.of());
        this.mediaTypes = mediaTypes;
    }

    static Components of(OpenAPI openApi) {
        return of(openApi, Set.of());
    }

    static Components of(OpenAPI openApi, Set<Schema<?>> withLostExample) {
        return new Components(
                Optional.ofNullable(openApi.getComponents()).orElseGet(io.swagger.v3.oas.models.Components::new),
                new MediaTypes(new LocalRefs(openApi), withLostExample));
    }

    List<ApiMediaType> mediaTypes(Content content, JsonPointer pointer) {
        return mediaTypes.of(content, pointer);
    }

    Parameter resolve(Parameter parameter) {
        return named(parameter.get$ref(), PARAMETER_REFERENCE_PREFIX, parameters).orElse(parameter);
    }

    ApiResponse resolve(ApiResponse response) {
        return named(response.get$ref(), RESPONSE_REFERENCE_PREFIX, responses).orElse(response);
    }

    RequestBody resolve(RequestBody body) {
        return sharedName(body).map(this::shared).orElse(body);
    }

    /** Returns the shared request body of a name that {@link #sharedName} returned. */
    RequestBody shared(String name) {
        return requestBodies.get(name);
    }

    /** Returns the shared response of a name that {@link #sharedName} returned. */
    ApiResponse sharedResponse(String name) {
        return responses.get(name);
    }

    /** Returns the shared parameter of a name that {@link #sharedName} returned. */
    Parameter sharedParameter(String name) {
        return parameters.get(name);
    }

    /** Returns the name of the shared request body that {@code body} refers to, when the document defines it. */
    Optional<String> sharedName(RequestBody body) {
        return definedName(body.get$ref(), REQUEST_BODY_REFERENCE_PREFIX, requestBodies);
    }

    Optional<String> sharedName(ApiResponse response) {
        return definedName(response.get$ref(), RESPONSE_REFERENCE_PREFIX, responses);
    }

    Optional<String> sharedName(Parameter parameter) {
        return definedName(parameter.get$ref(), PARAMETER_REFERENCE_PREFIX, parameters);
    }

    private static Optional<String> definedName(String reference, String prefix, Map<String, ?> definitions) {
        return Optional.ofNullable(reference)
                .filter(ref -> ref.startsWith(prefix))
                .map(ref -> ref.substring(prefix.length()))
                .filter(name -> definitions.get(name) != null);
    }

    private static <T> Optional<T> named(String reference, String prefix, Map<String, T> definitions) {
        return Optional.ofNullable(reference)
                .filter(ref -> ref.startsWith(prefix))
                .map(ref -> definitions.get(ref.substring(prefix.length())));
    }
}
