// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.OpenApiContext;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Finds the schemas a client can send or receive: those written in a parameter or a body, inline or shared through
 * {@code components}, and every named schema they refer to, directly or through other named schemas.
 */
final class ReachableSchemas {

    private static final String PATHS = "paths";
    private static final String RESPONSES = "responses";
    private static final String REQUEST_BODY = "requestBody";
    private static final String REQUEST_BODIES = "requestBodies";
    private static final String PARAMETERS = "parameters";
    private static final String COMPONENTS = "components";
    private static final String SCHEMAS = "schemas";
    // "paths" and the path come first; then either the path's own "parameters", or a method and what it holds.
    private static final int PATH_MEMBER = 2;
    private static final int OPERATION_MEMBER = 3;

    private ReachableSchemas() {}

    static List<ApiSchemaNode> inResponses(OpenApiContext document) {
        return reachedFrom(document, ReachableSchemas::isInResponse);
    }

    static List<ApiSchemaNode> inRequests(OpenApiContext document) {
        return reachedFrom(document, ReachableSchemas::isInRequest);
    }

    /** Returns the schemas a 2xx response of an operation can send, with the named schemas they refer to. */
    // ponytail: a success response shared under components.responses is not followed; springdoc writes none.
    static List<ApiSchemaNode> inSuccessResponses(OpenApiContext document) {
        return reachedFrom(document, ReachableSchemas::isInSuccessResponse);
    }

    // "paths", the path, the method, "responses" and then the status code.
    private static boolean isInSuccessResponse(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        return isUnder(schema, OPERATION_MEMBER, RESPONSES)
                && tokens.size() > OPERATION_MEMBER + 1
                && tokens.get(OPERATION_MEMBER + 1).startsWith("2");
    }

    private static List<ApiSchemaNode> reachedFrom(OpenApiContext document, Predicate<ApiSchemaNode> inline) {
        Set<String> reachable = reachableNames(document, inline);
        return document.schemas().stream()
                .filter(inline.or(schema -> namedSchema(schema).filter(reachable::contains).isPresent()))
                .toList();
    }

    private static Set<String> reachableNames(OpenApiContext document, Predicate<ApiSchemaNode> inline) {
        Map<String, List<ApiSchemaNode>> named = byName(document);
        Deque<String> pending = new ArrayDeque<>(referencedBy(document.schemas().stream().filter(inline).toList()));
        Set<String> reachable = new HashSet<>();
        while (!pending.isEmpty()) {
            String name = pending.pop();
            if (reachable.add(name)) {
                pending.addAll(referencedBy(named.getOrDefault(name, List.of())));
            }
        }
        return reachable;
    }

    // Grouped once, so that following a reference does not search the whole document again.
    private static Map<String, List<ApiSchemaNode>> byName(OpenApiContext document) {
        return document.schemas().stream()
                .filter(schema -> namedSchema(schema).isPresent())
                .collect(Collectors.groupingBy(schema -> namedSchema(schema).orElseThrow()));
    }

    private static List<String> referencedBy(List<ApiSchemaNode> schemas) {
        return schemas.stream().flatMap(schema -> schema.referencedSchemaName().stream()).toList();
    }

    private static boolean isInResponse(ApiSchemaNode schema) {
        return isUnder(schema, OPERATION_MEMBER, RESPONSES) || isShared(schema, RESPONSES);
    }

    private static boolean isInRequest(ApiSchemaNode schema) {
        return isUnder(schema, PATH_MEMBER, PARAMETERS)
                || isUnder(schema, OPERATION_MEMBER, PARAMETERS)
                || isUnder(schema, OPERATION_MEMBER, REQUEST_BODY)
                || isShared(schema, REQUEST_BODIES)
                || isShared(schema, PARAMETERS);
    }

    // Only the shared definitions that the paths use are among the document's schemas.
    private static boolean isShared(ApiSchemaNode schema, String kind) {
        List<String> tokens = schema.pointer().tokens();
        return tokens.size() > 1 && tokens.get(0).equals(COMPONENTS) && tokens.get(1).equals(kind);
    }

    private static boolean isUnder(ApiSchemaNode schema, int position, String member) {
        List<String> tokens = schema.pointer().tokens();
        return tokens.size() > position && tokens.get(0).equals(PATHS) && tokens.get(position).equals(member);
    }

    // A named schema, or anything inside one, sits at /components/schemas/{name}/...
    private static Optional<String> namedSchema(ApiSchemaNode schema) {
        List<String> tokens = schema.pointer().tokens();
        boolean named = tokens.size() > 2 && tokens.get(0).equals(COMPONENTS) && tokens.get(1).equals(SCHEMAS);
        return named ? Optional.of(tokens.get(2)) : Optional.empty();
    }
}
