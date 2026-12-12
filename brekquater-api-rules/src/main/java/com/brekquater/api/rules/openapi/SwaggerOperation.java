// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.ApiMediaType;
import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiParameter;
import com.brekquater.api.rules.ApiResponse;
import com.brekquater.api.rules.ApiSecurityRequirement;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.JsonPointer;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** {@link ApiOperation} backed by a swagger-models {@link Operation} (Adapter pattern). */
final class SwaggerOperation implements ApiOperation {

    private static final String PATHS = "paths";
    private static final String SECURITY = "security";
    private static final String PARAMETERS = "parameters";
    private static final String REQUEST_BODY = "requestBody";
    private static final String CONTENT = "content";
    private static final String IGNORE_EXTENSION = "x-brekquater-ignore";
    private static final String PUBLIC_EXTENSION = "x-brekquater-public";
    private static final String SUNSET_EXTENSION = "x-sunset";

    private final HttpMethod method;
    private final String path;
    private final Operation operation;
    private final List<Parameter> pathItemParameters;
    private final Components components;
    // Read once: many rules ask for them, and reading a body walks the schemas it refers to.
    private final List<ApiMediaType> requestContent;
    private final List<ApiResponse> responses;

    SwaggerOperation(OperationSource source, Components components) {
        this.method = source.method();
        this.path = source.path();
        this.operation = source.operation();
        this.pathItemParameters = source.pathItemParameters();
        this.components = components;
        this.requestContent = readRequestContent();
        this.responses = Responses.of(operation.getResponses(), pointer(), components);
    }

    @Override
    public HttpMethod method() {
        return method;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public JsonPointer pointer() {
        return JsonPointer.root().append(PATHS).append(path).append(method.pathItemKey());
    }

    @Override
    public Optional<String> operationId() {
        return Optional.ofNullable(operation.getOperationId());
    }

    @Override
    public Optional<String> summary() {
        return Optional.ofNullable(operation.getSummary());
    }

    @Override
    public Optional<String> description() {
        return Optional.ofNullable(operation.getDescription());
    }

    @Override
    public List<String> tags() {
        return Optional.ofNullable(operation.getTags()).orElse(List.of()).stream()
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public List<ApiParameter> parameters() {
        List<Located> own = resolved(
                Optional.ofNullable(operation.getParameters()).orElse(List.of()), pointer().append(PARAMETERS));
        Stream<Located> inherited = resolved(pathItemParameters, JsonPointer.root().append(PATHS).append(path)
                        .append(PARAMETERS))
                .stream()
                .filter(shared -> own.stream().noneMatch(redefined -> isSameParameter(shared, redefined)));
        return Stream.concat(inherited, own.stream()).map(SwaggerOperation::view).toList();
    }

    /** A parameter, and where it is written. */
    private record Located(Parameter parameter, JsonPointer pointer) {}

    private static ApiParameter view(Located located) {
        Parameter parameter = located.parameter();
        return new ApiParameter(
                parameter.getName(),
                parameter.getIn(),
                Optional.ofNullable(parameter.getDescription()),
                boundedAbove(parameter),
                located.pointer());
    }

    // A schema behind a $ref is not followed, so it counts as bounded rather than report what may be fine.
    private static boolean boundedAbove(Parameter parameter) {
        return parameter.getSchema() != null
                && (parameter.getSchema().get$ref() != null || SchemaShapes.boundedAbove(parameter.getSchema()));
    }

    // The position is counted before anything is left out, so that the pointer names the entry as written.
    private List<Located> resolved(List<Parameter> declared, JsonPointer list) {
        return IntStream.range(0, declared.size())
                .filter(index -> declared.get(index) != null)
                .mapToObj(index -> new Located(
                        components.resolve(declared.get(index)), list.append(String.valueOf(index))))
                .filter(located -> located.parameter().getName() != null && located.parameter().getIn() != null)
                .toList();
    }

    // OpenAPI identifies a parameter by its name and location; the operation's own one replaces the path's.
    private static boolean isSameParameter(Located first, Located second) {
        return first.parameter().getName().equals(second.parameter().getName())
                && first.parameter().getIn().equals(second.parameter().getIn());
    }

    @Override
    public boolean hasRequestBody() {
        return operation.getRequestBody() != null;
    }

    @Override
    public List<ApiMediaType> requestContent() {
        return requestContent;
    }

    @Override
    public List<ApiResponse> responses() {
        return responses;
    }

    private List<ApiMediaType> readRequestContent() {
        return Optional.ofNullable(operation.getRequestBody())
                .map(components::resolve)
                .map(body -> components.mediaTypes(body.getContent(), pointer().append(REQUEST_BODY).append(CONTENT)))
                .orElse(List.of());
    }

    @Override
    public Optional<List<ApiSecurityRequirement>> declaredSecurity() {
        return Optional.ofNullable(operation.getSecurity())
                .map(requirements -> SecurityRequirements.of(requirements, pointer().append(SECURITY)));
    }

    @Override
    public boolean deprecated() {
        return Boolean.TRUE.equals(operation.getDeprecated());
    }

    @Override
    public Optional<String> sunset() {
        return Optional.ofNullable(extensions().get(SUNSET_EXTENSION)).map(String::valueOf);
    }

    @Override
    public boolean markedPublic() {
        Object marker = extensions().get(PUBLIC_EXTENSION);
        // springdoc writes a boolean when the extension is declared with parseValue = true, and a string otherwise.
        return Boolean.TRUE.equals(marker) || "true".equalsIgnoreCase(String.valueOf(marker));
    }

    @Override
    public Set<String> ignoredRuleIds() {
        Object declared = extensions().getOrDefault(IGNORE_EXTENSION, Set.of());
        // Anything that is not a list, such as a single string, is a malformed opt-out and ignores nothing.
        return declared instanceof Collection<?> ruleIds ? sorted(ruleIds) : Set.of();
    }

    private Map<String, Object> extensions() {
        return Optional.ofNullable(operation.getExtensions()).orElse(Map.of());
    }

    private static Set<String> sorted(Collection<?> values) {
        Set<String> sorted = values.stream().map(String::valueOf).collect(Collectors.toCollection(TreeSet::new));
        return Collections.unmodifiableSet(sorted);
    }
}
